package com.stratlab.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.ComparisonEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.MonteCarloRunEntity;
import com.stratlab.app.entity.StrategyConfigEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.AssetRepository;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Запазени настройки, сравнения и заявки за Monte Carlo. */
@DatabaseTest
@Transactional
class UserDataServicesTest {

    @Autowired
    private StrategyConfigService configs;
    @Autowired
    private ComparisonService comparisons;
    @Autowired
    private MonteCarloService monteCarlo;
    @Autowired
    private BacktestRepository backtests;
    @Autowired
    private UserRepository users;
    @Autowired
    private AssetRepository assets;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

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
    void configsAreListedByNameAndOnlyForTheirOwner() {
        configs.create(user.getId(), "DCA", "Б", Map.of());
        configs.create(user.getId(), "BUY_AND_HOLD", "  А  ", null);
        configs.create(other.getId(), "DCA", "Чужда", Map.of());

        assertThat(configs.list(user.getId())).extracting(StrategyConfigEntity::getName).containsExactly("А", "Б");
    }

    @Test
    void configIsValidated() {
        configs.create(user.getId(), "DCA", "Моя", Map.of());

        assertInvalid(() -> configs.create(user.getId(), "DCA", "Моя", Map.of()));      // същото име
        assertInvalid(() -> configs.create(user.getId(), "DCA", " ", Map.of()));
        assertInvalid(() -> configs.create(user.getId(), "DCA", null, Map.of()));
        assertInvalid(() -> configs.create(user.getId(), "DCA", "x".repeat(81), Map.of()));
        assertInvalid(() -> configs.create(user.getId(), "MAGIC", "Друга", Map.of()));
        assertInvalid(() -> configs.create(user.getId(), "DCA", "Друга", Map.of("amount", -1)));
        assertThat(configs.create(other.getId(), "DCA", "Моя", Map.of())).isNotNull();   // друг потребител може
    }

    @Test
    void configCanBeChangedAndDeletedOnlyByItsOwner() {
        StrategyConfigEntity config = configs.create(user.getId(), "DCA", "Моя", Map.of());

        // Собственото име не се брои за повторено.
        configs.update(user.getId(), config.getId(), "DCA", "Моя", Map.of("amount", 200));

        assertThat(configs.get(user.getId(), config.getId()).getParameters()).containsEntry("amount", 200);
        assertNotFound(() -> configs.update(other.getId(), config.getId(), "DCA", "Х", Map.of()));
        assertNotFound(() -> configs.delete(other.getId(), config.getId()));

        configs.delete(user.getId(), config.getId());
        assertThat(configs.list(user.getId())).isEmpty();
    }

    @Test
    void comparisonKeepsTheChosenOrder() {
        BacktestEntity first = doneBacktest(user);
        BacktestEntity second = doneBacktest(user);

        Long id = comparisons.create(user.getId(), "Кое е по-добро", List.of(second.getId(), first.getId())).getId();
        entityManager.flush();
        entityManager.clear();

        ComparisonEntity found = comparisons.get(user.getId(), id);
        assertThat(found.getItems()).extracting(item -> item.getBacktest().getId())
                .containsExactly(second.getId(), first.getId());
        assertNotFound(() -> comparisons.get(other.getId(), id));

        comparisons.delete(user.getId(), id);
        assertThat(comparisons.list(user.getId())).isEmpty();
        assertThat(backtests.existsById(first.getId())).as("самите backtest-и остават").isTrue();
    }

    @Test
    void comparisonHasFromTwoToFiveDifferentFinishedBacktests() {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            ids.add(doneBacktest(user).getId());
        }
        Long queued = backtests.save(TestData.buyAndHold(user, asset)).getId();
        Long foreign = doneBacktest(other).getId();

        assertInvalid(() -> comparisons.create(user.getId(), "Едно", ids.subList(0, 1)));
        assertInvalid(() -> comparisons.create(user.getId(), "Шест", ids));
        assertInvalid(() -> comparisons.create(user.getId(), "Повторено", List.of(ids.get(0), ids.get(0))));
        assertInvalid(() -> comparisons.create(user.getId(), "Чакащ", List.of(ids.get(0), queued)));
        assertNotFound(() -> comparisons.create(user.getId(), "Чужд", List.of(ids.get(0), foreign)));
        assertThat(comparisons.create(user.getId(), "Пет", ids.subList(0, 5)).getItems()).hasSize(5);
    }

    @Test
    void monteCarloRunGoesToTheQueue() {
        BacktestEntity backtest = doneBacktest(user);

        MonteCarloRunEntity withSeed = monteCarlo.submit(user.getId(), backtest.getId(), 1_000, 252, 42L);
        MonteCarloRunEntity randomSeed = monteCarlo.submit(user.getId(), backtest.getId(), 100, 1, null);

        assertThat(withSeed.getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(withSeed.getRandomSeed()).isEqualTo(42);
        assertThat(monteCarlo.list(user.getId(), backtest.getId())).containsExactly(randomSeed, withSeed);
        assertThat(monteCarlo.get(user.getId(), withSeed.getId())).isEqualTo(withSeed);
        assertNotFound(() -> monteCarlo.get(other.getId(), withSeed.getId()));
    }

    @Test
    void monteCarloRequestIsValidated() {
        Long done = doneBacktest(user).getId();
        Long queued = backtests.save(TestData.buyAndHold(user, asset)).getId();

        assertInvalid(() -> monteCarlo.submit(user.getId(), queued, 1_000, 252, null));
        assertInvalid(() -> monteCarlo.submit(user.getId(), done, 99, 252, null));
        assertInvalid(() -> monteCarlo.submit(user.getId(), done, 100_001, 252, null));
        assertInvalid(() -> monteCarlo.submit(user.getId(), done, 1_000, 0, null));
        assertInvalid(() -> monteCarlo.submit(user.getId(), done, 1_000, 3_651, null));
        assertNotFound(() -> monteCarlo.submit(other.getId(), done, 1_000, 252, null));
    }

    private BacktestEntity doneBacktest(UserEntity owner) {
        BacktestEntity backtest = backtests.save(TestData.buyAndHold(owner, asset));
        TestData.markDone(jdbc, backtest.getId());
        entityManager.refresh(backtest);
        return backtest;
    }

    private static void assertInvalid(Runnable action) {
        assertThatExceptionOfType(InvalidRequestException.class).isThrownBy(action::run);
    }

    private static void assertNotFound(Runnable action) {
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(action::run);
    }
}
