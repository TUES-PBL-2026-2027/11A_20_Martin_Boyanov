package com.stratlab.app.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.BacktestMetricsEntity;
import com.stratlab.app.entity.CommissionKind;
import com.stratlab.app.entity.ComparisonEntity;
import com.stratlab.app.entity.ComparisonItemEntity;
import com.stratlab.app.entity.DataSource;
import com.stratlab.app.entity.EquityPointEntity;
import com.stratlab.app.entity.EquityPointId;
import com.stratlab.app.entity.IngestionRunEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.entity.PriceBarEntity;
import com.stratlab.app.entity.PriceBarId;
import com.stratlab.app.entity.StrategyConfigEntity;
import com.stratlab.app.entity.TradeEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.engine.marketdata.AssetType;
import com.stratlab.engine.montecarlo.Histogram;
import com.stratlab.engine.portfolio.Side;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

/**
 * Всяка същност се записва и се чете обратно от истинския PostgreSQL. Самото стартиране на
 * контекста вече е проверка: {@code ddl-auto: validate} сравнява същностите със схемата от Flyway.
 * Всеки тест е в транзакция, която накрая се връща.
 */
@DatabaseTest
@Transactional
class EntityMappingTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private UserRepository users;
    @Autowired
    private AssetRepository assets;
    @Autowired
    private PriceBarRepository priceBars;
    @Autowired
    private StrategyTypeRepository strategyTypes;
    @Autowired
    private StrategyConfigRepository configs;
    @Autowired
    private BacktestRepository backtests;
    @Autowired
    private BacktestMetricsRepository metrics;
    @Autowired
    private TradeRepository trades;
    @Autowired
    private EquityPointRepository equityPoints;
    @Autowired
    private MonteCarloRunRepository monteCarloRuns;
    @Autowired
    private ComparisonRepository comparisons;
    @Autowired
    private IngestionRunRepository ingestionRuns;

    private UserEntity user;
    private AssetEntity asset;

    @BeforeEach
    void saveUserAndAsset() {
        user = users.save(TestData.user());
        asset = assets.save(TestData.stock(user));
    }

    @Test
    void userIsFoundByEmailInAnyCase() {
        assertThat(user.getCreatedAt()).as("попълва се от базата").isNotNull();
        reload();

        UserEntity found = users.findByEmail(user.getEmail().toUpperCase()).orElseThrow();

        assertThat(found.getId()).isEqualTo(user.getId());
        assertThat(found.getDisplayName()).isEqualTo("Тест");
    }

    @Test
    void assetKeepsItsEnumTypes() {
        reload();

        AssetEntity found = assets.findBySymbolAndSource(asset.getSymbol(), DataSource.TIINGO).orElseThrow();

        assertThat(found.getType()).isEqualTo(AssetType.STOCK);
        assertThat(found.getSource()).isEqualTo(DataSource.TIINGO);
        assertThat(found.isTracked()).isTrue();
        assertThat(found.getAddedBy().getId()).isEqualTo(user.getId());
        assertThat(assets.findBySymbolAndSource(asset.getSymbol(), DataSource.BINANCE)).isEmpty();
    }

    @Test
    void priceBarsAreReadByPeriodInOrder() {
        // Дните са в три различни партиции и са записани разбъркано.
        for (String day : List.of("2024-01-02", "2014-06-02", "2023-12-29", "2024-01-03")) {
            entityManager.persist(bar(LocalDate.parse(day)));
        }
        reload();

        List<PriceBarEntity> found = priceBars.findPeriod(asset.getId(),
                LocalDate.parse("2023-12-29"), LocalDate.parse("2024-01-02"));

        assertThat(found).extracting(PriceBarEntity::getBarDate)
                .containsExactly(LocalDate.parse("2023-12-29"), LocalDate.parse("2024-01-02"));
        assertThat(found.get(0).getClose()).isEqualByComparingTo("104.12345678");
    }

    @Test
    void strategyCatalogIsReadFromJson() {
        Map<String, Object> fast = strategyTypes.findById("SMA_CROSSOVER").orElseThrow()
                .getParameterSchema().get("fast");

        assertThat(fast).isEqualTo(Map.of("type", "integer", "min", 2, "max", 200, "default", 50));
    }

    @Test
    void strategyConfigKeepsItsParameters() {
        StrategyConfigEntity config = configs.save(new StrategyConfigEntity(user, "RSI_MEAN_REVERSION", "Моят RSI",
                Map.of("period", 14, "oversold", 27.5)));
        assertThat(config.getCreatedAt()).isNotNull();
        assertThat(config.getUpdatedAt()).isNotNull();
        reload();

        StrategyConfigEntity found = configs.findByIdAndUserId(config.getId(), user.getId()).orElseThrow();

        assertThat(found.getParameters()).isEqualTo(Map.of("period", 14, "oversold", 27.5));
        assertThat(configs.findByIdAndUserId(config.getId(), user.getId() + 1)).isEmpty();
    }

    @Test
    void newBacktestIsQueuedByTheDatabase() {
        BacktestEntity backtest = backtests.save(new BacktestEntity(user, asset, null, "DCA",
                Map.of("amount", 100, "intervalDays", 30), TestData.START, TestData.END,
                new BigDecimal("10000.50"), CommissionKind.FIXED, new BigDecimal("1.25")));
        assertThat(backtest.getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(backtest.getAttempts()).isZero();
        assertThat(backtest.getCreatedAt()).isNotNull();
        reload();

        BacktestEntity found = backtests.findByIdAndUserId(backtest.getId(), user.getId()).orElseThrow();

        assertThat(found.getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(found.getStartedAt()).isNull();
        assertThat(found.getFinishedAt()).isNull();
        assertThat(found.getParameters()).isEqualTo(Map.of("amount", 100, "intervalDays", 30));
        assertThat(found.getInitialCapital()).isEqualByComparingTo("10000.50");
        assertThat(found.getCommissionKind()).isEqualTo(CommissionKind.FIXED);
        assertThat(found.getCommissionValue()).isEqualByComparingTo("1.25");
        assertThat(found.getAsset().getSymbol()).isEqualTo(asset.getSymbol());
    }

    @Test
    void backtestCannotUseSomeoneElsesConfig() {
        UserEntity other = users.save(TestData.user());
        StrategyConfigEntity foreign = configs.save(new StrategyConfigEntity(other, "DCA", "Чужда", Map.of()));

        BacktestEntity backtest = new BacktestEntity(user, asset, foreign, "DCA", Map.of(), TestData.START,
                TestData.END, BigDecimal.TEN, CommissionKind.PERCENT, BigDecimal.ZERO);

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> backtests.saveAndFlush(backtest))
                .withMessageContaining("fk_backtests_config");
    }

    @Test
    void backtestResultIsSavedAndRead() {
        BacktestEntity backtest = backtests.save(TestData.buyAndHold(user, asset));
        metrics.save(new BacktestMetricsEntity(backtest, new BigDecimal("11000.00"), new BigDecimal("0.1"),
                new BigDecimal("0.1"), new BigDecimal("0.05"), new BigDecimal("0.2"), null, 1, null));
        trades.save(new TradeEntity(backtest, TestData.START.plusDays(2), Side.SELL, BigDecimal.TEN, BigDecimal.ONE,
                BigDecimal.ZERO));
        trades.save(new TradeEntity(backtest, TestData.START.plusDays(1), Side.BUY, BigDecimal.TEN, BigDecimal.ONE,
                new BigDecimal("0.01")));
        for (int day : new int[] {1, 0, 2}) {
            entityManager.persist(new EquityPointEntity(
                    new EquityPointId(backtest.getId(), TestData.START.plusDays(day)), new BigDecimal(10_000 + day)));
        }
        reload();

        BacktestMetricsEntity foundMetrics = metrics.findById(backtest.getId()).orElseThrow();
        assertThat(foundMetrics.getFinalEquity()).isEqualByComparingTo("11000");
        assertThat(foundMetrics.getSharpe()).isNull();
        assertThat(foundMetrics.getWinRate()).isNull();
        assertThat(trades.findByBacktestIdOrderByTradeDateAscIdAsc(backtest.getId()))
                .extracting(TradeEntity::getSide).containsExactly(Side.BUY, Side.SELL);
        assertThat(equityPoints.findCurve(backtest.getId()))
                .extracting(point -> point.getEquity().intValue()).containsExactly(10_000, 10_001, 10_002);
    }

    @Test
    void monteCarloRunKeepsItsHistogram() {
        BacktestEntity backtest = backtests.save(TestData.buyAndHold(user, asset));
        MonteCarloRunEntity run = monteCarloRuns.save(new MonteCarloRunEntity(backtest, 1_000, 252, 42));
        assertThat(run.getStatus()).isEqualTo(JobStatus.QUEUED);
        Histogram histogram = new Histogram(List.of(1.5, 2.5, 3.5), List.of(400, 600));
        run.setResult(new BigDecimal("1.60"), new BigDecimal("2.60"), new BigDecimal("3.40"),
                new BigDecimal("0.25"), histogram);
        reload();

        MonteCarloRunEntity found = monteCarloRuns
                .findByBacktestIdOrderByCreatedAtDescIdDesc(backtest.getId()).get(0);

        assertThat(found.getHistogram()).isEqualTo(histogram);
        assertThat(found.getRandomSeed()).isEqualTo(42);
        assertThat(found.getP50()).isEqualByComparingTo("2.6");
        // Точно този вид на JSON-а е описан в схемата.
        assertThat(entityManager.createNativeQuery("""
                SELECT histogram = '{"bins": [1.5, 2.5, 3.5], "counts": [400, 600]}'::jsonb
                FROM   monte_carlo_runs WHERE id = :id""").setParameter("id", run.getId()).getSingleResult())
                .isEqualTo(true);
    }

    @Test
    void comparisonIsSavedWithItsItemsInOrder() {
        BacktestEntity first = backtests.save(TestData.buyAndHold(user, asset));
        BacktestEntity second = backtests.save(TestData.buyAndHold(user, asset));
        ComparisonEntity comparison = new ComparisonEntity(user, "Кое е по-добро");
        comparison.add(second);
        comparison.add(first);
        comparisons.save(comparison);
        reload();

        ComparisonEntity found = comparisons.findByIdAndUserId(comparison.getId(), user.getId()).orElseThrow();

        assertThat(found.getItems()).extracting(item -> item.getBacktest().getId())
                .containsExactly(second.getId(), first.getId());
        assertThat(found.getItems()).extracting(ComparisonItemEntity::getPosition)
                .containsExactly((short) 1, (short) 2);
    }

    @Test
    void comparisonCannotContainSomeoneElsesBacktest() {
        UserEntity other = users.save(TestData.user());
        BacktestEntity foreign = backtests.save(TestData.buyAndHold(other, asset));
        ComparisonEntity comparison = new ComparisonEntity(user, "Чуждо");
        comparison.add(foreign);
        comparisons.save(comparison);

        assertThatExceptionOfType(ConstraintViolationException.class)
                .isThrownBy(() -> entityManager.flush())
                .withMessageContaining("fk_comparison_items_backtest");
    }

    @Test
    void ingestionRunStartsAsQueued() {
        IngestionRunEntity run = ingestionRuns.save(new IngestionRunEntity(asset, TestData.START, TestData.END));
        reload();

        IngestionRunEntity found = ingestionRuns.findById(run.getId()).orElseThrow();

        assertThat(found.getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(found.getRowsInserted()).isNull();
        assertThat(found.getAsset().getId()).isEqualTo(asset.getId());
    }

    /** Праща промените в базата и забравя заредените обекти, за да се четат наистина от нея. */
    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private PriceBarEntity bar(LocalDate date) {
        return new PriceBarEntity(new PriceBarId(asset.getId(), date), new BigDecimal("100"), new BigDecimal("105"),
                new BigDecimal("99"), new BigDecimal("104.12345678"), new BigDecimal("1000"));
    }
}
