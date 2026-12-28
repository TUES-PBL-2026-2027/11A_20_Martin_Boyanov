package com.stratlab.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.CommissionKind;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.StrategyConfigEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.AssetRepository;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@DatabaseTest
@Transactional
class BacktestServiceTest {

    @Autowired
    private BacktestService service;
    @Autowired
    private StrategyConfigService configService;
    @Autowired
    private BacktestRepository backtests;
    @Autowired
    private UserRepository users;
    @Autowired
    private AssetRepository assets;

    private UserEntity user;
    private UserEntity other;
    private AssetEntity asset;

    @BeforeEach
    void saveUsersAndAsset() {
        user = users.save(TestData.user());
        other = users.save(TestData.user());
        asset = assets.save(TestData.stock(user));
    }

    @Test
    void validRequestGoesToTheQueueWithAllParameters() {
        BacktestEntity backtest = service.submit(user.getId(), strategy("SMA_CROSSOVER", Map.of("slow", 100)));

        assertThat(backtest.getStatus()).isEqualTo(JobStatus.QUEUED);
        // fast не е подаден, затова в снимката влиза стойността по подразбиране.
        assertThat(backtest.getParameters()).isEqualTo(Map.of("fast", 50, "slow", 100));
        assertThat(service.history(user.getId())).containsExactly(backtest);
        assertThat(service.metrics(user.getId(), backtest.getId())).isEmpty();
    }

    @Test
    void savedConfigGivesTheStrategyAndItsParameters() {
        StrategyConfigEntity config = configService.create(user.getId(), "DCA", "Месечно", Map.of("amount", 250.5));

        BacktestEntity backtest = service.submit(user.getId(), config(config.getId()));

        assertThat(backtest.getStrategyCode()).isEqualTo("DCA");
        assertThat(backtest.getParameters()).isEqualTo(Map.of("amount", 250.5, "intervalDays", 30));
        assertThat(backtest.getStrategyConfig().getId()).isEqualTo(config.getId());
    }

    @Test
    void laterConfigChangeDoesNotTouchTheBacktest() {
        StrategyConfigEntity config = configService.create(user.getId(), "DCA", "Месечно", Map.of("amount", 100));
        BacktestEntity backtest = service.submit(user.getId(), config(config.getId()));

        configService.update(user.getId(), config.getId(), "DCA", "Месечно", Map.of("amount", 999));

        assertThat(service.get(user.getId(), backtest.getId()).getParameters()).containsEntry("amount", 100);
    }

    @Test
    void rejectsInvalidStrategy() {
        assertInvalid(strategy("MAGIC", Map.of()), "MAGIC");
        assertInvalid(strategy(null, null), "Непозната стратегия");
        assertInvalid(strategy("SMA_CROSSOVER", Map.of("fast", 200, "slow", 100)), "Бързият период");
        assertInvalid(strategy("DCA", Map.of("amount", 0)), "amount");
    }

    @Test
    void rejectsInvalidPeriod() {
        assertInvalid(period(TestData.END, TestData.START), "преди края");
        assertInvalid(period(TestData.START, TestData.START), "преди края");
        assertInvalid(period(null, TestData.END), "преди края");
        assertInvalid(period(TestData.START, LocalDate.now().plusDays(5)), "бъдещето");
    }

    @ParameterizedTest
    @CsvSource({
            "0,           PERCENT, 0.1",
            "-5,          PERCENT, 0.1",
            "1000000001,  PERCENT, 0.1",
            "100.001,     PERCENT, 0.1",       // базата пази стотинки
            "1000,        PERCENT, 100",
            "1000,        PERCENT, -1",
            "1000,        PERCENT, 99.9999999",  // би се закръглило до 100
            "1000,        FIXED,   -1",
            "1000,        FIXED,   100001",
            "1000,        ,        1",
            "1000,        FIXED,   ",
            ",            FIXED,   1"
    })
    void rejectsInvalidCapitalOrCommission(BigDecimal capital, CommissionKind kind, BigDecimal commission) {
        assertInvalid(new NewBacktest(asset.getId(), null, "BUY_AND_HOLD", Map.of(), TestData.START, TestData.END,
                capital, kind, commission), "");
    }

    @Test
    void rejectsConfigTogetherWithStrategy() {
        StrategyConfigEntity config = configService.create(user.getId(), "DCA", "Месечно", Map.of());

        assertInvalid(new NewBacktest(asset.getId(), config.getId(), "DCA", null, TestData.START, TestData.END,
                BigDecimal.TEN, CommissionKind.PERCENT, BigDecimal.ZERO), "или запазена настройка");
    }

    @Test
    void doesNotFindMissingOrForeignThings() {
        StrategyConfigEntity foreign = configService.create(other.getId(), "DCA", "Чужда", Map.of());
        BacktestEntity mine = service.submit(user.getId(), strategy("BUY_AND_HOLD", Map.of()));

        assertNotFound(() -> service.submit(user.getId(), config(foreign.getId())));
        assertNotFound(() -> service.submit(-1L, strategy("BUY_AND_HOLD", Map.of())));
        assertNotFound(() -> service.submit(user.getId(), new NewBacktest(-1L, null, "BUY_AND_HOLD", Map.of(),
                TestData.START, TestData.END, BigDecimal.TEN, CommissionKind.PERCENT, BigDecimal.ZERO)));
        assertNotFound(() -> service.get(other.getId(), mine.getId()));
        assertNotFound(() -> service.trades(other.getId(), mine.getId()));
        assertNotFound(() -> service.equityCurve(other.getId(), mine.getId()));
        assertNotFound(() -> service.metrics(other.getId(), mine.getId()));
        assertThat(service.history(other.getId())).isEmpty();
    }

    private NewBacktest strategy(String code, Map<String, ? extends Number> parameters) {
        return new NewBacktest(asset.getId(), null, code, parameters, TestData.START, TestData.END,
                new BigDecimal("10000"), CommissionKind.PERCENT, new BigDecimal("0.1"));
    }

    private NewBacktest config(Long configId) {
        return new NewBacktest(asset.getId(), configId, null, null, TestData.START, TestData.END,
                new BigDecimal("10000"), CommissionKind.PERCENT, new BigDecimal("0.1"));
    }

    private NewBacktest period(LocalDate start, LocalDate end) {
        return new NewBacktest(asset.getId(), null, "BUY_AND_HOLD", Map.of(), start, end,
                new BigDecimal("10000"), CommissionKind.PERCENT, new BigDecimal("0.1"));
    }

    private void assertInvalid(NewBacktest request, String messagePart) {
        long before = backtests.count();
        assertThatExceptionOfType(InvalidRequestException.class)
                .isThrownBy(() -> service.submit(user.getId(), request))
                .withMessageContaining(messagePart);
        assertThat(backtests.count()).isEqualTo(before);
    }

    private static void assertNotFound(Runnable action) {
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(action::run);
    }
}
