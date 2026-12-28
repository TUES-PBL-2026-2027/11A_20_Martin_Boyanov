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
import org.springframework.jdbc.core.JdbcTemplate;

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

    /** Прави чакащ backtest завършен, без да го изпълнява. */
    public static void markDone(JdbcTemplate jdbc, Long backtestId) {
        jdbc.update("UPDATE backtests SET status = 'DONE', started_at = now(), finished_at = now() WHERE id = ?",
                backtestId);
    }

    /**
     * Изпразва тестовата база в контейнера. За тестовете, които не са в една транзакция. Каталогът
     * на стратегиите остава.
     */
    public static void deleteAll(JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE users, assets CASCADE");
    }

    /** Цени за последователни календарни дни от {@link #START}: отваряне = затваряне. */
    public static void insertPrices(JdbcTemplate jdbc, Long assetId, double... prices) {
        for (int i = 0; i < prices.length; i++) {
            jdbc.update("INSERT INTO price_bars VALUES (?, ?, ?, ?, ?, ?, 1000)",
                    assetId, START.plusDays(i), prices[i], prices[i], prices[i], prices[i]);
        }
    }
}
