package com.stratlab.app.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.AssetRepository;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.MonteCarloRunRepository;
import com.stratlab.app.repository.UserRepository;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/** С profile worker задачите се изпълняват сами, без някой да вика processNext(). */
@DatabaseTest
@ActiveProfiles("worker")
@TestPropertySource(properties = "stratlab.worker.poll-interval=100ms")
class WorkerTest {

    @Autowired
    private BacktestRepository backtests;
    @Autowired
    private MonteCarloRunRepository runs;
    @Autowired
    private UserRepository users;
    @Autowired
    private AssetRepository assets;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void picksUpNewJobsByItself() {
        UserEntity user = users.save(TestData.user());
        AssetEntity asset = assets.save(TestData.stock(user));
        TestData.insertPrices(jdbc, asset.getId(), 100, 100, 110, 105);

        Long backtestId = backtests.save(TestData.buyAndHold(user, asset)).getId();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(backtests.findById(backtestId).orElseThrow().getStatus()).isEqualTo(JobStatus.DONE));

        Long runId = runs.save(new MonteCarloRunEntity(
                backtests.findById(backtestId).orElseThrow(), 200, 20, 7)).getId();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(runs.findById(runId).orElseThrow().getStatus()).isEqualTo(JobStatus.DONE));
    }
}
