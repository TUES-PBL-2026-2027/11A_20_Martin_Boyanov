package com.stratlab.app;

import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.CommissionKind;
import com.stratlab.app.entity.DataSource;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.engine.marketdata.AssetType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Валидни същности за тестовете. Имейлите и символите са различни при всяко извикване. */
public final class TestData {

    public static final LocalDate START = LocalDate.of(2024, 1, 1);
    public static final LocalDate END = LocalDate.of(2024, 12, 31);

    private TestData() {
    }

    public static UserEntity user() {
        return new UserEntity("user-" + UUID.randomUUID() + "@example.com", "$2a$10$hash", "Тест");
    }

    public static AssetEntity stock(UserEntity addedBy) {
        String symbol = "T" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new AssetEntity(symbol, "Тестова акция", AssetType.STOCK, DataSource.TIINGO, "USD", addedBy);
    }

    public static BacktestEntity buyAndHold(UserEntity user, AssetEntity asset) {
        return new BacktestEntity(user, asset, null, "BUY_AND_HOLD", Map.of(), START, END,
                new BigDecimal("10000"), CommissionKind.PERCENT, new BigDecimal("0.1"));
    }
}
