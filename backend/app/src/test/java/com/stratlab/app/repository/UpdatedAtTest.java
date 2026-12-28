package com.stratlab.app.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.TestData;
import com.stratlab.app.entity.StrategyConfigEntity;
import com.stratlab.app.entity.UserEntity;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Отделно от другите тестове, защото now() се сменя само между две транзакции. */
@DatabaseTest
class UpdatedAtTest {

    @Autowired
    private UserRepository users;
    @Autowired
    private StrategyConfigRepository configs;

    @Test
    void triggerMovesUpdatedAtOnEveryChange() {
        UserEntity user = users.save(TestData.user());
        StrategyConfigEntity config = configs.save(new StrategyConfigEntity(user, "DCA", "Вноски", Map.of()));

        config.update("DCA", "Месечни вноски", Map.of("intervalDays", 30));
        StrategyConfigEntity updated = configs.save(config);

        assertThat(updated.getName()).isEqualTo("Месечни вноски");
        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
        assertThat(configs.findById(config.getId()).orElseThrow().getUpdatedAt()).isEqualTo(updated.getUpdatedAt());

        users.delete(user);   // каскадно изтрива и настройката
        assertThat(configs.findById(config.getId())).isEmpty();
    }
}
