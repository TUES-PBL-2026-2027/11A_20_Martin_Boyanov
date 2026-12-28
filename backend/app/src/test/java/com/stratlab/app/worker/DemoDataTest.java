package com.stratlab.app.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.BacktestMetricsEntity;
import com.stratlab.app.entity.CommissionKind;
import com.stratlab.app.entity.DataSource;
import com.stratlab.app.entity.EquityPointEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.entity.TradeEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.AssetRepository;
import com.stratlab.app.repository.UserRepository;
import com.stratlab.app.service.BacktestService;
import com.stratlab.app.service.MonteCarloService;
import com.stratlab.app.service.NewBacktest;
import com.stratlab.engine.backtest.BacktestRequest;
import com.stratlab.engine.montecarlo.MonteCarloResult;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Целият път върху {@code database/demo-data.sql}. Там Buy &amp; Hold е сметнат само със SQL, а тук
 * същият backtest минава през услугата, опашката и engine. Двете трябва да дадат едно и също.
 */
@DatabaseTest
class DemoDataTest {

    @Autowired
    private BacktestService backtests;
    @Autowired
    private MonteCarloService monteCarlo;
    @Autowired
    private JobProcessor<BacktestRequest, BacktestOutcome> backtestProcessor;
    @Autowired
    private JobProcessor<MonteCarloInput, MonteCarloResult> monteCarloProcessor;
    @Autowired
    private UserRepository users;
    @Autowired
    private AssetRepository assets;
    @Autowired
    private JdbcTemplate jdbc;

    private Long userId;

    @BeforeEach
    void loadDemoData() throws IOException {
        TestData.deleteAll(jdbc);
        jdbc.execute(Files.readString(Path.of("../../database/demo-data.sql")));
        userId = users.findByEmail("demo@stratlab.local").map(UserEntity::getId).orElseThrow();
    }

    @Test
    void engineGivesTheSameResultAsTheSql() {
        Long sqlId = jdbc.queryForObject("SELECT id FROM backtests WHERE status = 'DONE'", Long.class);
        Long engineId = submitBuyAndHold();
        runAll(backtestProcessor);

        assertThat(backtests.get(userId, engineId).getStatus()).isEqualTo(JobStatus.DONE);
        BacktestMetricsEntity expected = backtests.metrics(userId, sqlId).orElseThrow();
        BacktestMetricsEntity actual = backtests.metrics(userId, engineId).orElseThrow();
        // SQL-ът смята от капитал, закръглен до стотинка, затова има малък допуск.
        Offset<BigDecimal> tolerance = within(new BigDecimal("0.00001"));
        assertThat(actual.getFinalEquity()).isCloseTo(expected.getFinalEquity(), within(new BigDecimal("0.01")));
        assertThat(actual.getTotalReturn()).isCloseTo(expected.getTotalReturn(), tolerance);
        assertThat(actual.getCagr()).isCloseTo(expected.getCagr(), tolerance);
        assertThat(actual.getMaxDrawdown()).isCloseTo(expected.getMaxDrawdown(), tolerance);
        assertThat(actual.getVolatility()).isCloseTo(expected.getVolatility(), tolerance);
        assertThat(actual.getSharpe()).isCloseTo(expected.getSharpe(), tolerance);
        assertThat(actual.getTradesCount()).isEqualTo(expected.getTradesCount());
        assertThat(actual.getWinRate()).isNull();

        assertSameTrade(backtests.trades(userId, engineId), backtests.trades(userId, sqlId));
        assertSameCurve(backtests.equityCurve(userId, engineId), backtests.equityCurve(userId, sqlId));
    }

    @Test
    void queuedSmaBacktestFromTheDemoDataIsExecuted() {
        BacktestEntity queued = backtests.history(userId).stream()
                .filter(backtest -> backtest.getStatus() == JobStatus.QUEUED).findFirst().orElseThrow();

        runAll(backtestProcessor);

        assertThat(backtests.get(userId, queued.getId()).getStatus()).isEqualTo(JobStatus.DONE);
        BacktestMetricsEntity metrics = backtests.metrics(userId, queued.getId()).orElseThrow();
        assertThat(metrics.getTradesCount()).isPositive().isEqualTo(backtests.trades(userId, queued.getId()).size());
        assertThat(metrics.getWinRate()).isBetween(BigDecimal.ZERO, BigDecimal.ONE);
    }

    @Test
    void monteCarloForecastIsRepeatable() {
        Long backtestId = submitBuyAndHold();
        runAll(backtestProcessor);
        Long first = monteCarlo.submit(userId, backtestId, 1_000, 252, 42L).getId();
        Long second = monteCarlo.submit(userId, backtestId, 1_000, 252, 42L).getId();
        runAll(monteCarloProcessor);

        MonteCarloRunEntity result = monteCarlo.get(userId, first);
        assertThat(result.getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(result.getP5()).isLessThan(result.getP50());
        assertThat(result.getP50()).isLessThan(result.getP95());
        assertThat(result.getProbLoss()).isBetween(BigDecimal.ZERO, BigDecimal.ONE);
        assertThat(result.getHistogram().counts().stream().mapToInt(Integer::intValue).sum()).isEqualTo(1_000);

        MonteCarloRunEntity repeated = monteCarlo.get(userId, second);
        assertThat(repeated.getP50()).isEqualTo(result.getP50());
        assertThat(repeated.getHistogram()).isEqualTo(result.getHistogram());
    }

    private Long submitBuyAndHold() {
        Long assetId = assets.findBySymbolAndSource("DEMO", DataSource.TIINGO).orElseThrow().getId();
        return backtests.submit(userId, new NewBacktest(assetId, null, "BUY_AND_HOLD", Map.of(),
                LocalDate.of(2022, 1, 3), LocalDate.of(2024, 12, 31), new BigDecimal("10000"),
                CommissionKind.PERCENT, new BigDecimal("0.1"))).getId();
    }

    private static void runAll(JobProcessor<?, ?> processor) {
        while (processor.processNext()) {
            // докато опашката се изпразни
        }
    }

    private static void assertSameTrade(List<TradeEntity> actual, List<TradeEntity> expected) {
        assertThat(actual).hasSize(1);
        assertThat(expected).hasSize(1);
        assertThat(actual.get(0).getTradeDate()).isEqualTo(expected.get(0).getTradeDate());
        assertThat(actual.get(0).getSide()).isEqualTo(expected.get(0).getSide());
        assertThat(actual.get(0).getPrice()).isEqualByComparingTo(expected.get(0).getPrice());
        assertThat(actual.get(0).getQuantity())
                .isCloseTo(expected.get(0).getQuantity(), within(new BigDecimal("0.000000001")));
        assertThat(actual.get(0).getCommission())
                .isCloseTo(expected.get(0).getCommission(), within(new BigDecimal("0.0000001")));
    }

    private static void assertSameCurve(List<EquityPointEntity> actual, List<EquityPointEntity> expected) {
        assertThat(actual).hasSameSizeAs(expected).hasSizeGreaterThan(700);
        for (int i = 0; i < actual.size(); i++) {
            assertThat(actual.get(i).getPointDate()).isEqualTo(expected.get(i).getPointDate());
            assertThat(actual.get(i).getEquity())
                    .isCloseTo(expected.get(i).getEquity(), within(new BigDecimal("0.01")));
        }
    }
}
