package com.stratlab.app.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.AssetRepository;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.MonteCarloRunRepository;
import com.stratlab.app.repository.UserRepository;
import com.stratlab.engine.backtest.BacktestRequest;
import com.stratlab.engine.montecarlo.MonteCarloResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** Опашката и изпълнението с истински транзакции, затова тестовете чистят базата сами. */
@DatabaseTest
class JobQueueTest {

    @Autowired
    private BacktestQueue backtestQueue;
    @Autowired
    private MonteCarloQueue monteCarloQueue;
    @Autowired
    private JobProcessor<BacktestRequest, BacktestOutcome> backtestProcessor;
    @Autowired
    private JobProcessor<MonteCarloInput, MonteCarloResult> monteCarloProcessor;
    @Autowired
    private BacktestRepository backtests;
    @Autowired
    private MonteCarloRunRepository runs;
    @Autowired
    private UserRepository users;
    @Autowired
    private AssetRepository assets;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private JdbcTemplate jdbc;

    private UserEntity user;
    private AssetEntity asset;

    @BeforeEach
    void cleanDatabase() {
        TestData.deleteAll(jdbc);
        user = users.save(TestData.user());
        asset = assets.save(TestData.stock(user));
    }

    @Test
    void emptyQueueGivesNothing() {
        assertThat(backtestQueue.claim()).isEmpty();
        assertThat(monteCarloQueue.claim()).isEmpty();
        assertThat(backtestProcessor.processNext()).isFalse();
        assertThat(monteCarloProcessor.processNext()).isFalse();
    }

    @Test
    void oldestJobIsClaimedFirst() {
        Long first = submit();
        Long second = submit();

        assertThat(backtestQueue.claim()).contains(first);
        assertThat(backtestQueue.claim()).contains(second);
        assertThat(backtestQueue.claim()).isEmpty();

        BacktestEntity claimed = backtests.findById(first).orElseThrow();
        assertThat(claimed.getStatus()).isEqualTo(JobStatus.RUNNING);
        assertThat(claimed.getAttempts()).isEqualTo((short) 1);
        assertThat(claimed.getStartedAt()).isNotNull();
    }

    @Test
    void secondWorkerSkipsTheJobLockedByTheFirst() {
        Long first = submit();
        Long second = submit();
        Long firstRun = submitMonteCarlo(first);
        Long secondRun = submitMonteCarlo(first);

        transaction.executeWithoutResult(status -> {
            // Първият worker е взел задача, но транзакцията му още не е приключила.
            assertThat(backtestQueue.claim()).contains(first);
            assertThat(monteCarloQueue.claim()).contains(firstRun);

            // Вторият не чака и не взима същата, а продължава със следващата.
            assertThat(inAnotherThread(backtestQueue)).contains(second);
            assertThat(inAnotherThread(monteCarloQueue)).contains(secondRun);
            assertThat(inAnotherThread(backtestQueue)).isEmpty();
        });
    }

    @Test
    void manyWorkersNeverClaimTheSameJob() {
        List<Long> submitted = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            submitted.add(submit());
        }
        List<Long> claimed = Collections.synchronizedList(new ArrayList<>());

        List<CompletableFuture<Void>> workers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            workers.add(CompletableFuture.runAsync(() -> {
                Optional<Long> id;
                while ((id = backtestQueue.claim()).isPresent()) {
                    claimed.add(id.get());
                }
            }));
        }
        CompletableFuture.allOf(workers.toArray(CompletableFuture[]::new)).orTimeout(30, TimeUnit.SECONDS).join();

        assertThat(claimed).containsExactlyInAnyOrderElementsOf(submitted);
    }

    @Test
    void successfulBacktestIsSavedWithItsResults() {
        TestData.insertPrices(jdbc, asset.getId(), 100, 100, 110);
        Long id = submit();

        assertThat(backtestProcessor.processNext()).isTrue();

        BacktestEntity done = backtests.findById(id).orElseThrow();
        assertThat(done.getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(done.getErrorMessage()).isNull();
        assertThat(done.getFinishedAt()).isAfterOrEqualTo(done.getStartedAt());
        assertThat(count("backtest_metrics", id)).isEqualTo(1);
        assertThat(count("trades", id)).isEqualTo(1);
        assertThat(count("equity_points", id)).isEqualTo(3);
        // 10 000 / 1,001 · 1,1 = 10 989,01
        assertThat(jdbc.queryForObject("SELECT final_equity::text FROM backtest_metrics", String.class))
                .isEqualTo("10989.01");
    }

    @Test
    void backtestWithoutEnoughPricesFailsWithAClearMessage() {
        TestData.insertPrices(jdbc, asset.getId(), 100);   // само един ден
        Long id = submit();

        assertThat(backtestProcessor.processNext()).isTrue();

        BacktestEntity failed = backtests.findById(id).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(failed.getErrorMessage()).contains("Няма достатъчно цени", asset.getSymbol());
        assertThat(failed.getFinishedAt()).isNotNull();
    }

    @Test
    void resultIsSavedCompletelyOrNotAtAll() {
        TestData.insertPrices(jdbc, asset.getId(), 100, 100, 110);
        Long id = submit();
        // Последната точка от кривата вече я има, затова записът гърми чак накрая.
        jdbc.update("INSERT INTO equity_points VALUES (?, ?, 1)", id, TestData.START.plusDays(2));

        assertThat(backtestProcessor.processNext()).isTrue();

        BacktestEntity failed = backtests.findById(id).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(failed.getErrorMessage()).as("без вътрешни подробности")
                .isEqualTo("Неочаквана грешка при изпълнението");
        assertThat(count("backtest_metrics", id)).isZero();
        assertThat(count("trades", id)).isZero();
        assertThat(count("equity_points", id)).as("само добавената от теста").isEqualTo(1);
    }

    @Test
    void oneFailedJobDoesNotStopTheNext() {
        AssetEntity withPrices = assets.save(TestData.stock(user));
        TestData.insertPrices(jdbc, withPrices.getId(), 100, 110);
        Long bad = submit();
        Long good = backtests.save(TestData.buyAndHold(user, withPrices)).getId();

        assertThat(backtestProcessor.processNext()).isTrue();
        assertThat(backtestProcessor.processNext()).isTrue();

        assertThat(backtests.findById(bad).orElseThrow().getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(backtests.findById(good).orElseThrow().getStatus()).isEqualTo(JobStatus.DONE);
    }

    @Test
    void monteCarloThatGrowsWithoutLimitFailsWithAClearMessage() {
        // Два дни с +50% и хоризонт 10 години: числото не може да се запише.
        TestData.insertPrices(jdbc, asset.getId(), 100, 100, 150, 225);
        Long backtestId = submit();
        backtestProcessor.processNext();
        Long runId = runs.save(new MonteCarloRunEntity(
                backtests.findById(backtestId).orElseThrow(), 100, 3_650, 1)).getId();

        assertThat(monteCarloProcessor.processNext()).isTrue();

        MonteCarloRunEntity failed = runs.findById(runId).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(failed.getErrorMessage()).contains("твърде");
        assertThat(failed.getP50()).isNull();
    }

    private Long submit() {
        return backtests.save(TestData.buyAndHold(user, asset)).getId();
    }

    private Long submitMonteCarlo(Long backtestId) {
        return runs.save(new MonteCarloRunEntity(backtests.findById(backtestId).orElseThrow(), 100, 10, 1)).getId();
    }

    private static Optional<Long> inAnotherThread(JobQueue<?, ?> queue) {
        return CompletableFuture.supplyAsync(queue::claim).orTimeout(10, TimeUnit.SECONDS).join();
    }

    private int count(String table, Long backtestId) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE backtest_id = ?", Integer.class,
                backtestId);
    }
}
