-- =====================================================================
-- Примерни заявки, които приложението ще ползва (върху demo-data.sql).
-- =====================================================================

-- 1. История на backtest-овете на потребител (екран „История“).
SELECT id, symbol, strategy_name, status,
       round(total_return * 100, 2) AS return_pct,
       round(max_drawdown * 100, 2) AS max_dd_pct
FROM   v_backtest_summary
WHERE  user_id = (SELECT id FROM users WHERE email = 'demo@stratlab.local')
ORDER  BY created_at DESC;

-- 2. Цени за графиката: само 2024 г. PostgreSQL чете само партицията price_bars_2024.
EXPLAIN (COSTS OFF)
SELECT bar_date, close
FROM   price_bars
WHERE  asset_id = (SELECT id FROM assets WHERE symbol = 'DEMO')
  AND  bar_date BETWEEN '2024-01-01' AND '2024-12-31';

-- 3. Месечна доходност на актив (последна цена на затваряне за всеки месец).
WITH month_close AS (
    SELECT DISTINCT ON (date_trunc('month', bar_date))
           date_trunc('month', bar_date)::date AS month, close
    FROM   price_bars
    WHERE  asset_id = (SELECT id FROM assets WHERE symbol = 'DEMO')
    ORDER  BY date_trunc('month', bar_date), bar_date DESC
)
SELECT month, close,
       round((close / lag(close) OVER (ORDER BY month) - 1) * 100, 2) AS return_pct
FROM   month_close
ORDER  BY month
LIMIT  6;

-- 4. Графика на спадовете (drawdown) за backtest: колко % под досегашния връх.
SELECT point_date, equity,
       max(equity) OVER (ORDER BY point_date)                                AS peak,
       round((1 - equity / max(equity) OVER (ORDER BY point_date)) * 100, 2) AS drawdown_pct
FROM   equity_points
WHERE  backtest_id = (SELECT min(id) FROM backtests WHERE status = 'DONE')
ORDER  BY drawdown_pct DESC
LIMIT  3;

-- 5. Класиране: най-добрият backtest на всеки потребител за всяка стратегия.
SELECT *
FROM  (SELECT user_id, strategy_name, symbol, round(total_return * 100, 2) AS return_pct,
              rank() OVER (PARTITION BY user_id, strategy_name ORDER BY total_return DESC) AS place
       FROM   v_backtest_summary
       WHERE  status = 'DONE') ranked
WHERE  place = 1;

-- 6. Worker: взима следващата задача от опашката.
BEGIN;
SELECT claim_next_backtest() AS claimed_id;
SELECT id, status, attempts, started_at IS NOT NULL AS has_started FROM backtests ORDER BY id;
ROLLBACK;

-- 7. Ingest: добавя нови цени; вече записаните дни се прескачат.
BEGIN;
INSERT INTO price_bars (asset_id, bar_date, open, high, low, close, volume)
SELECT asset_id, bar_date, open, high, low, close, volume
FROM   price_bars
WHERE  asset_id = (SELECT id FROM assets WHERE symbol = 'DEMO') AND bar_date >= '2024-12-30'
ON CONFLICT (asset_id, bar_date) DO NOTHING;
ROLLBACK;
