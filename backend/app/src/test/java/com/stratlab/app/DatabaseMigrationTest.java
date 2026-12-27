package com.stratlab.app;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Пуска Flyway миграциите върху истински PostgreSQL и проверява резултата. */
@SpringBootTest
@Testcontainers
class DatabaseMigrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void appliesAllMigrations() {
        assertThat(jdbc.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class))
                .containsExactly("1", "2");
    }

    @Test
    void createsAllTables() {
        // Без партициите на price_bars и служебната таблица на Flyway.
        assertThat(jdbc.queryForList("""
                SELECT c.relname
                FROM   pg_class c
                JOIN   pg_namespace n ON n.oid = c.relnamespace
                WHERE  n.nspname = 'public'
                AND    c.relkind IN ('r', 'p')
                AND    NOT c.relispartition
                AND    c.relname <> 'flyway_schema_history'
                """, String.class))
                .containsExactlyInAnyOrder(
                        "users", "assets", "price_bars", "strategy_types", "strategy_configs",
                        "backtests", "backtest_metrics", "trades", "equity_points",
                        "monte_carlo_runs", "comparisons", "comparison_items", "ingestion_runs");
    }

    @Test
    void seedsStrategyCatalog() {
        assertThat(jdbc.queryForList("SELECT code FROM strategy_types", String.class))
                .containsExactlyInAnyOrder("BUY_AND_HOLD", "DCA", "SMA_CROSSOVER", "RSI_MEAN_REVERSION");
    }
}
