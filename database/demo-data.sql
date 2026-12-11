-- =====================================================================
-- Демо данни за разработка и за примерните заявки (НЕ е Flyway миграция).
-- Активът DEMO е измислен: цените му се генерират по формула и не са реални.
-- =====================================================================
BEGIN;

INSERT INTO users (email, password_hash, display_name)
VALUES ('demo@stratlab.local', '$2a$10$demo.hash.only.for.local.development.xxxxxxxxxxxxxxx', 'Демо потребител');

INSERT INTO assets (symbol, name, type, source, currency, added_by)
VALUES ('DEMO', 'Демо актив (синтетични данни)', 'STOCK', 'TIINGO', 'USD',
        (SELECT id FROM users WHERE email = 'demo@stratlab.local'));

-- Около 3 години работни дни (пон–пет) с тренд и вълни.
INSERT INTO price_bars (asset_id, bar_date, open, high, low, close, volume)
SELECT a.id, d.day, p.open, greatest(p.open, p.close) * 1.006, least(p.open, p.close) * 0.994, p.close,
       round(1000000 + 200000 * sin(d.n / 3.0))
FROM   assets a
CROSS  JOIN LATERAL (
    SELECT day::date, row_number() OVER (ORDER BY day) AS n
    FROM   generate_series('2022-01-03'::date, '2024-12-31'::date, interval '1 day') AS day
    WHERE  extract(isodow FROM day) < 6
) d
CROSS  JOIN LATERAL (
    SELECT round((100 * exp(0.0004 * d.n + 0.12 * sin(d.n / 40.0) + 0.03 * sin(d.n / 7.0)))::numeric, 4) AS close,
           round((100 * exp(0.0004 * d.n + 0.12 * sin(d.n / 40.0) + 0.03 * sin(d.n / 7.0))
                  * (1 - 0.003 * sin(d.n)))::numeric, 4)                                          AS open
) p
WHERE  a.symbol = 'DEMO';

INSERT INTO strategy_configs (user_id, strategy_code, name, parameters)
SELECT id, 'BUY_AND_HOLD', 'Еталон', '{}' FROM users WHERE email = 'demo@stratlab.local';

-- Завършен backtest: Buy & Hold върху DEMO, 10 000 USD, комисионна 0,1%.
INSERT INTO backtests (user_id, asset_id, strategy_config_id, strategy_code, parameters,
                       start_date, end_date, initial_capital, commission_kind, commission_value,
                       status, attempts, created_at, started_at, finished_at)
SELECT u.id, a.id, c.id, 'BUY_AND_HOLD', '{}', '2022-01-03', '2024-12-31', 10000, 'PERCENT', 0.1,
       'DONE', 1, now() - interval '5 minutes', now() - interval '4 minutes', now() - interval '4 minutes'
FROM   users u, assets a, strategy_configs c
WHERE  u.email = 'demo@stratlab.local' AND a.symbol = 'DEMO' AND c.user_id = u.id;

-- Сигналът е в първия ден, а изпълнението е на цената на отваряне на ВТОРИЯ ден (без look-ahead).
INSERT INTO trades (backtest_id, trade_date, side, price, quantity, commission)
SELECT b.id, pb.bar_date, 'BUY', pb.open,
       round(b.initial_capital / (pb.open * 1.001), 10),
       round(b.initial_capital / (pb.open * 1.001) * pb.open * 0.001, 8)
FROM   backtests b
JOIN   price_bars pb ON pb.asset_id = b.asset_id
WHERE  b.status = 'DONE'
  AND  pb.bar_date = (SELECT bar_date FROM price_bars WHERE asset_id = b.asset_id
                      AND bar_date > b.start_date ORDER BY bar_date LIMIT 1);

-- Кривата на капитала: преди покупката е само кеш, след нея е количество × цена на затваряне.
INSERT INTO equity_points (backtest_id, point_date, equity)
SELECT b.id, pb.bar_date,
       CASE WHEN pb.bar_date < t.trade_date THEN b.initial_capital
            ELSE round(t.quantity * pb.close
                       + (b.initial_capital - t.quantity * t.price - t.commission), 2) END
FROM   backtests b
JOIN   trades t      ON t.backtest_id = b.id
JOIN   price_bars pb ON pb.asset_id = b.asset_id AND pb.bar_date BETWEEN b.start_date AND b.end_date
WHERE  b.status = 'DONE';

-- Метриките се изчисляват от кривата с прозоречни функции.
INSERT INTO backtest_metrics (backtest_id, final_equity, total_return, cagr, max_drawdown,
                              volatility, sharpe, trades_count, win_rate)
WITH curve AS (
    SELECT backtest_id, point_date, equity,
           max(equity) OVER w                                AS peak,
           equity / lag(equity) OVER w - 1                   AS daily_ret
    FROM   equity_points
    WINDOW w AS (PARTITION BY backtest_id ORDER BY point_date)
), agg AS (
    SELECT backtest_id,
           (array_agg(equity ORDER BY point_date DESC))[1] AS final_equity,
           (array_agg(equity ORDER BY point_date))[1]      AS first_equity,
           max(point_date) - min(point_date)               AS days,
           max(1 - equity / peak)                          AS max_dd,
           avg(daily_ret)                                  AS mean_ret,
           stddev_samp(daily_ret)                          AS sd_ret
    FROM   curve
    GROUP  BY backtest_id
)
SELECT backtest_id,
       final_equity,
       final_equity / first_equity - 1,
       power(final_equity / first_equity, 365.0 / days) - 1,
       max_dd,
       sd_ret * sqrt(252),
       CASE WHEN sd_ret > 0 THEN mean_ret / sd_ret * sqrt(252) END,
       (SELECT count(*) FROM trades t WHERE t.backtest_id = agg.backtest_id),
       NULL                                                 -- няма затворена сделка → няма win rate
FROM   agg;

-- Чакащ backtest: SMA 20/100 върху същия актив (ще го вземе worker-ът).
INSERT INTO backtests (user_id, asset_id, strategy_code, parameters, start_date, end_date, initial_capital)
SELECT u.id, a.id, 'SMA_CROSSOVER', '{"fast": 20, "slow": 100}', '2022-01-03', '2024-12-31', 10000
FROM   users u, assets a
WHERE  u.email = 'demo@stratlab.local' AND a.symbol = 'DEMO';

COMMIT;
