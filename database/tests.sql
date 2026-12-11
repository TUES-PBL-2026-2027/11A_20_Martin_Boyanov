-- =====================================================================
-- Тестове на ограниченията: всяка проверка трябва да ОТХВЪРЛИ лошите данни.
-- Пуска се върху празна база след schema.sql и seed.sql (без demo-data.sql). Накрая всичко се връща (ROLLBACK).
--   psql -d stratlab -v ON_ERROR_STOP=1 -f tests.sql
-- =====================================================================
BEGIN;

CREATE PROCEDURE pg_temp.expect_error(label text, stmt text) LANGUAGE plpgsql AS $$
BEGIN
    BEGIN
        EXECUTE stmt;
    EXCEPTION WHEN others THEN
        RAISE NOTICE 'OK   %  →  %', rpad(label, 46), SQLERRM;
        RETURN;
    END;
    RAISE EXCEPTION 'FAIL %: заявката трябваше да бъде отхвърлена', label;
END $$;

-- Валидни базови данни
INSERT INTO users (id, email, password_hash, display_name) OVERRIDING SYSTEM VALUE VALUES
    (1, 'ivan@example.com',  '$2a$10$hash', 'Иван'),
    (2, 'maria@example.com', '$2a$10$hash', 'Мария');
INSERT INTO assets (id, symbol, name, type, source, currency) OVERRIDING SYSTEM VALUE VALUES
    (1, 'SPY',     'SPDR S&P 500 ETF', 'ETF',    'TIINGO',  'USD'),
    (2, 'BTCUSDT', 'Bitcoin / Tether', 'CRYPTO', 'BINANCE', 'USDT');
INSERT INTO strategy_configs (id, user_id, strategy_code, name, parameters) OVERRIDING SYSTEM VALUE VALUES
    (1, 1, 'SMA_CROSSOVER', 'Моят SMA', '{"fast": 20, "slow": 100}'),
    (2, 2, 'DCA',           'Месечно',  '{"amount": 100, "intervalDays": 30}');
INSERT INTO backtests (id, user_id, asset_id, strategy_config_id, strategy_code, parameters,
                       start_date, end_date, initial_capital) OVERRIDING SYSTEM VALUE VALUES
    (1, 1, 1, 1, 'SMA_CROSSOVER', '{"fast": 20, "slow": 100}', '2020-01-01', '2024-12-31', 10000),
    (2, 2, 1, 2, 'DCA',           '{"amount": 100}',           '2020-01-01', '2024-12-31', 10000);
INSERT INTO comparisons (id, user_id, name) OVERRIDING SYSTEM VALUE VALUES (1, 1, 'Сравнение на Иван');

-- Потребители
CALL pg_temp.expect_error('имейл без @',
    $q$INSERT INTO users (email, password_hash, display_name) VALUES ('ivan.example.com', 'x', 'X')$q$);
CALL pg_temp.expect_error('повторен имейл с главни букви',
    $q$INSERT INTO users (email, password_hash, display_name) VALUES ('IVAN@example.com', 'x', 'X')$q$);

-- Активи и цени
CALL pg_temp.expect_error('символ с малки букви',
    $q$INSERT INTO assets (symbol, name, type, source, currency) VALUES ('aapl', 'Apple', 'STOCK', 'TIINGO', 'USD')$q$);
CALL pg_temp.expect_error('крипто от Tiingo',
    $q$INSERT INTO assets (symbol, name, type, source, currency) VALUES ('ETHUSD', 'Ether', 'CRYPTO', 'TIINGO', 'USD')$q$);
CALL pg_temp.expect_error('повторен символ от същия източник',
    $q$INSERT INTO assets (symbol, name, type, source, currency) VALUES ('SPY', 'Дубликат', 'ETF', 'TIINGO', 'USD')$q$);
CALL pg_temp.expect_error('high по-малко от close',
    $q$INSERT INTO price_bars VALUES (1, '2024-01-02', 100, 101, 99, 105, 1000)$q$);
CALL pg_temp.expect_error('отрицателна цена',
    $q$INSERT INTO price_bars VALUES (1, '2024-01-02', 1, 2, -1, 1, 1000)$q$);
CALL pg_temp.expect_error('два бара за един ден',
    $q$INSERT INTO price_bars VALUES (1, '2024-01-03', 1, 2, 1, 1, 0), (1, '2024-01-03', 1, 2, 1, 1, 0)$q$);

-- Стратегии
CALL pg_temp.expect_error('несъществуваща стратегия',
    $q$INSERT INTO strategy_configs (user_id, strategy_code, name) VALUES (1, 'MAGIC', 'x')$q$);
CALL pg_temp.expect_error('две конфигурации с едно име',
    $q$INSERT INTO strategy_configs (user_id, strategy_code, name) VALUES (1, 'DCA', 'Моят SMA')$q$);
CALL pg_temp.expect_error('параметри, които не са JSON обект',
    $q$INSERT INTO strategy_configs (user_id, strategy_code, name, parameters) VALUES (1, 'DCA', 'y', '[1,2]')$q$);

-- Backtest-ове
CALL pg_temp.expect_error('край преди начало',
    $q$INSERT INTO backtests (user_id, asset_id, strategy_code, parameters, start_date, end_date, initial_capital)
       VALUES (1, 1, 'DCA', '{}', '2024-01-01', '2023-01-01', 1000)$q$);
CALL pg_temp.expect_error('нулев капитал',
    $q$INSERT INTO backtests (user_id, asset_id, strategy_code, parameters, start_date, end_date, initial_capital)
       VALUES (1, 1, 'DCA', '{}', '2023-01-01', '2024-01-01', 0)$q$);
CALL pg_temp.expect_error('комисионна 150%',
    $q$INSERT INTO backtests (user_id, asset_id, strategy_code, parameters, start_date, end_date, initial_capital, commission_value)
       VALUES (1, 1, 'DCA', '{}', '2023-01-01', '2024-01-01', 1000, 150)$q$);
CALL pg_temp.expect_error('чужда конфигурация (на Мария)',
    $q$INSERT INTO backtests (user_id, asset_id, strategy_config_id, strategy_code, parameters, start_date, end_date, initial_capital)
       VALUES (1, 1, 2, 'DCA', '{}', '2023-01-01', '2024-01-01', 1000)$q$);
CALL pg_temp.expect_error('DONE без finished_at',
    $q$UPDATE backtests SET status = 'DONE', started_at = now() WHERE id = 1$q$);
CALL pg_temp.expect_error('FAILED без съобщение за грешка',
    $q$UPDATE backtests SET status = 'FAILED', started_at = now(), finished_at = now() WHERE id = 1$q$);
CALL pg_temp.expect_error('изтриване на актив с backtest-ове',
    $q$DELETE FROM assets WHERE id = 1$q$);

-- Резултати
CALL pg_temp.expect_error('спад над 100%',
    $q$INSERT INTO backtest_metrics VALUES (1, 5000, -0.5, -0.1, 1.5, 0.2, NULL, 3, 0.5)$q$);
CALL pg_temp.expect_error('сделка с нулево количество',
    $q$INSERT INTO trades (backtest_id, trade_date, side, price, quantity) VALUES (1, '2024-01-02', 'BUY', 100, 0)$q$);
CALL pg_temp.expect_error('Monte Carlo с 10 симулации',
    $q$INSERT INTO monte_carlo_runs (backtest_id, simulations, random_seed) VALUES (1, 10, 42)$q$);
CALL pg_temp.expect_error('Monte Carlo P5 > P95',
    $q$INSERT INTO monte_carlo_runs (backtest_id, random_seed, p5, p50, p95) VALUES (1, 42, 900, 1000, 800)$q$);

-- Сравнения
CALL pg_temp.expect_error('чужд backtest в сравнение',
    $q$INSERT INTO comparison_items VALUES (1, 2, 1, 1)$q$);
CALL pg_temp.expect_error('шести елемент в сравнение',
    $q$INSERT INTO comparison_items VALUES (1, 1, 1, 6)$q$);

-- Зареждане на цени
INSERT INTO ingestion_runs (asset_id, from_date, to_date) VALUES (1, '2024-01-01', '2024-12-31');
CALL pg_temp.expect_error('второ активно зареждане за същия актив',
    $q$INSERT INTO ingestion_runs (asset_id, from_date, to_date) VALUES (1, '2025-01-01', '2025-01-31')$q$);

-- Положителни проверки: каскади, SET NULL и опашката
DO $$
DECLARE
    claimed bigint;
BEGIN
    -- Изтриването на конфигурация оставя backtest-а, само го „откача“ от нея.
    DELETE FROM strategy_configs WHERE id = 1;
    IF (SELECT strategy_config_id FROM backtests WHERE id = 1) IS NOT NULL
       OR (SELECT user_id FROM backtests WHERE id = 1) <> 1 THEN
        RAISE EXCEPTION 'FAIL: SET NULL (strategy_config_id) не работи';
    END IF;
    RAISE NOTICE 'OK   %', rpad('изтрита конфигурация → backtest-ът остава', 46);

    -- Опашката дава най-старата задача и я маркира RUNNING.
    claimed := claim_next_backtest();
    IF claimed <> 1 OR (SELECT status FROM backtests WHERE id = 1) <> 'RUNNING' THEN
        RAISE EXCEPTION 'FAIL: claim_next_backtest върна %', claimed;
    END IF;
    RAISE NOTICE 'OK   %', rpad('claim_next_backtest() взе backtest 1', 46);

    -- Изтриването на потребител изтрива и неговите данни (каскадно).
    DELETE FROM users WHERE id = 2;
    IF EXISTS (SELECT 1 FROM backtests WHERE user_id = 2) THEN
        RAISE EXCEPTION 'FAIL: каскадното изтриване не работи';
    END IF;
    RAISE NOTICE 'OK   %', rpad('изтрит потребител → изтрити backtest-ове', 46);
END $$;

ROLLBACK;
