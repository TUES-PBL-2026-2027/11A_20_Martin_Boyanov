-- =====================================================================
-- StratLab: схема на базата данни (PostgreSQL 16)
-- Този файл ще стане първата Flyway миграция (V1__init.sql).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Изброими типове (ENUM)
-- ---------------------------------------------------------------------
CREATE TYPE asset_type      AS ENUM ('STOCK', 'ETF', 'CRYPTO');
CREATE TYPE data_source     AS ENUM ('TIINGO', 'BINANCE');
CREATE TYPE job_status      AS ENUM ('QUEUED', 'RUNNING', 'DONE', 'FAILED');
CREATE TYPE trade_side      AS ENUM ('BUY', 'SELL');
CREATE TYPE commission_kind AS ENUM ('PERCENT', 'FIXED');

-- ---------------------------------------------------------------------
-- 2. Потребители
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email          varchar(254) NOT NULL,
    password_hash  varchar(100) NOT NULL,              -- BCrypt хеш, никога паролата
    display_name   varchar(50)  NOT NULL,
    created_at     timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_email CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$')
);
-- Имейлът е уникален без значение от главни/малки букви.
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));

-- ---------------------------------------------------------------------
-- 3. Активи и исторически цени
-- ---------------------------------------------------------------------
CREATE TABLE assets (
    id          bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    symbol      varchar(20)  NOT NULL,
    name        varchar(120) NOT NULL,
    type        asset_type   NOT NULL,
    source      data_source  NOT NULL,
    currency    varchar(10)  NOT NULL,                 -- USD, USDT, ...
    is_tracked  boolean      NOT NULL DEFAULT true,    -- ingest обновява само следените
    added_by    bigint       REFERENCES users (id) ON DELETE SET NULL,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_assets_symbol_source UNIQUE (symbol, source),
    CONSTRAINT ck_assets_symbol_upper  CHECK (symbol = upper(symbol)),
    -- Крипто идва само от Binance, акции и ETF само от Tiingo.
    CONSTRAINT ck_assets_type_source   CHECK ((type = 'CRYPTO') = (source = 'BINANCE'))
);
CREATE INDEX ix_assets_name_lower ON assets (lower(name) text_pattern_ops);   -- търсене по начало на име

-- Дневни свещи (OHLCV). Слаба същност: идентифицира се от актив + дата.
CREATE TABLE price_bars (
    asset_id  bigint        NOT NULL REFERENCES assets (id) ON DELETE CASCADE,
    bar_date  date          NOT NULL,
    open      numeric(20,8) NOT NULL,
    high      numeric(20,8) NOT NULL,
    low       numeric(20,8) NOT NULL,
    close     numeric(20,8) NOT NULL,
    volume    numeric(28,8) NOT NULL,
    PRIMARY KEY (asset_id, bar_date),
    CONSTRAINT ck_price_bars_positive CHECK (low > 0),
    CONSTRAINT ck_price_bars_range    CHECK (high >= greatest(open, close) AND low <= least(open, close)),
    CONSTRAINT ck_price_bars_volume   CHECK (volume >= 0)
) PARTITION BY RANGE (bar_date);

-- Партиции: всичко преди 2015 г., по една на година до 2030 г. и резервна (DEFAULT).
CREATE TABLE price_bars_before_2015 PARTITION OF price_bars FOR VALUES FROM (MINVALUE) TO ('2015-01-01');
DO $$
BEGIN
    FOR y IN 2015..2030 LOOP
        EXECUTE format(
            'CREATE TABLE price_bars_%s PARTITION OF price_bars FOR VALUES FROM (%L) TO (%L)',
            y, make_date(y, 1, 1), make_date(y + 1, 1, 1));
    END LOOP;
END $$;
CREATE TABLE price_bars_default PARTITION OF price_bars DEFAULT;

-- ---------------------------------------------------------------------
-- 4. Стратегии
-- ---------------------------------------------------------------------
-- Каталог на стратегиите, които engine модулът поддържа (попълва се от seed.sql).
CREATE TABLE strategy_types (
    code              varchar(30) PRIMARY KEY,
    name              varchar(60) NOT NULL,
    description       text        NOT NULL,
    parameter_schema  jsonb       NOT NULL DEFAULT '{}',   -- допустими параметри: тип, min, max, default
    CONSTRAINT ck_strategy_types_code   CHECK (code ~ '^[A-Z][A-Z_]*$'),
    CONSTRAINT ck_strategy_types_schema CHECK (jsonb_typeof(parameter_schema) = 'object')
);

-- Запазена от потребителя конфигурация („моят SMA 20/100“).
CREATE TABLE strategy_configs (
    id             bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        bigint      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    strategy_code  varchar(30) NOT NULL REFERENCES strategy_types (code),
    name           varchar(80) NOT NULL,
    parameters     jsonb       NOT NULL DEFAULT '{}',
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_strategy_configs_user_name UNIQUE (user_id, name),
    CONSTRAINT uq_strategy_configs_id_user   UNIQUE (id, user_id),   -- цел на съставен FK от backtests
    CONSTRAINT ck_strategy_configs_params    CHECK (jsonb_typeof(parameters) = 'object')
);

-- ---------------------------------------------------------------------
-- 5. Backtest-ове и резултатите им
-- ---------------------------------------------------------------------
CREATE TABLE backtests (
    id                  bigint          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id             bigint          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    asset_id            bigint          NOT NULL REFERENCES assets (id) ON DELETE RESTRICT,
    strategy_config_id  bigint,                                  -- откъде е пуснат (може да се изтрие по-късно)
    strategy_code       varchar(30)     NOT NULL REFERENCES strategy_types (code),
    parameters          jsonb           NOT NULL,                -- снимка на параметрите в момента на пускане
    start_date          date            NOT NULL,
    end_date            date            NOT NULL,
    initial_capital     numeric(18,2)   NOT NULL,
    commission_kind     commission_kind NOT NULL DEFAULT 'PERCENT',
    commission_value    numeric(12,6)   NOT NULL DEFAULT 0,      -- 0.1 = 0,1% или 1.00 = 1 USD на сделка
    status              job_status      NOT NULL DEFAULT 'QUEUED',
    attempts            smallint        NOT NULL DEFAULT 0,
    error_message       text,
    created_at          timestamptz     NOT NULL DEFAULT now(),
    started_at          timestamptz,
    finished_at         timestamptz,
    CONSTRAINT uq_backtests_id_user UNIQUE (id, user_id),        -- цел на съставен FK от comparison_items
    -- Конфигурацията трябва да е на същия потребител. При изтриването ѝ се нулира само strategy_config_id.
    CONSTRAINT fk_backtests_config FOREIGN KEY (strategy_config_id, user_id)
        REFERENCES strategy_configs (id, user_id) ON DELETE SET NULL (strategy_config_id),
    CONSTRAINT ck_backtests_period     CHECK (start_date < end_date),
    CONSTRAINT ck_backtests_capital    CHECK (initial_capital > 0),
    CONSTRAINT ck_backtests_commission CHECK (commission_value >= 0
                                              AND (commission_kind <> 'PERCENT' OR commission_value < 100)),
    CONSTRAINT ck_backtests_params     CHECK (jsonb_typeof(parameters) = 'object'),
    CONSTRAINT ck_backtests_attempts   CHECK (attempts >= 0),
    -- Жизнен цикъл на задачата: кои времена трябва да са попълнени при всеки статус.
    CONSTRAINT ck_backtests_lifecycle CHECK (
           (status = 'QUEUED'  AND started_at IS NULL     AND finished_at IS NULL)
        OR (status = 'RUNNING' AND started_at IS NOT NULL AND finished_at IS NULL)
        OR (status IN ('DONE', 'FAILED') AND started_at IS NOT NULL
            AND finished_at IS NOT NULL AND finished_at >= started_at)),
    CONSTRAINT ck_backtests_error CHECK ((status = 'FAILED') = (error_message IS NOT NULL))
);
CREATE INDEX ix_backtests_user_created ON backtests (user_id, created_at DESC);     -- „моите backtest-ове“
CREATE INDEX ix_backtests_queue        ON backtests (created_at) WHERE status = 'QUEUED';  -- опашката
CREATE INDEX ix_backtests_asset        ON backtests (asset_id);
CREATE INDEX ix_backtests_config       ON backtests (strategy_config_id);

-- Обобщени метрики: 1:1 с backtest (споделен първичен ключ).
CREATE TABLE backtest_metrics (
    backtest_id    bigint        PRIMARY KEY REFERENCES backtests (id) ON DELETE CASCADE,
    final_equity   numeric(20,2) NOT NULL,
    total_return   numeric(12,6) NOT NULL,     -- 0.25 = +25%
    cagr           numeric(12,6) NOT NULL,
    max_drawdown   numeric(8,6)  NOT NULL,     -- 0.30 = спад от 30%
    volatility     numeric(12,6) NOT NULL,
    sharpe         numeric(12,6),              -- NULL, ако волатилността е 0
    trades_count   integer       NOT NULL,
    win_rate       numeric(8,6),               -- NULL, ако няма затворени сделки
    CONSTRAINT ck_metrics_equity   CHECK (final_equity >= 0),
    CONSTRAINT ck_metrics_return   CHECK (total_return >= -1),
    CONSTRAINT ck_metrics_drawdown CHECK (max_drawdown BETWEEN 0 AND 1),
    CONSTRAINT ck_metrics_vol      CHECK (volatility >= 0),
    CONSTRAINT ck_metrics_trades   CHECK (trades_count >= 0),
    CONSTRAINT ck_metrics_winrate  CHECK (win_rate BETWEEN 0 AND 1)
);

CREATE TABLE trades (
    id           bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    backtest_id  bigint        NOT NULL REFERENCES backtests (id) ON DELETE CASCADE,
    trade_date   date          NOT NULL,
    side         trade_side    NOT NULL,
    price        numeric(20,8) NOT NULL,
    quantity     numeric(28,10) NOT NULL,
    commission   numeric(18,8) NOT NULL DEFAULT 0,
    CONSTRAINT ck_trades_price      CHECK (price > 0),
    CONSTRAINT ck_trades_quantity   CHECK (quantity > 0),
    CONSTRAINT ck_trades_commission CHECK (commission >= 0)
);
CREATE INDEX ix_trades_backtest_date ON trades (backtest_id, trade_date);

-- Кривата на капитала: слаба същност (backtest + дата).
CREATE TABLE equity_points (
    backtest_id  bigint        NOT NULL REFERENCES backtests (id) ON DELETE CASCADE,
    point_date   date          NOT NULL,
    equity       numeric(20,2) NOT NULL,
    PRIMARY KEY (backtest_id, point_date),
    CONSTRAINT ck_equity_points_value CHECK (equity >= 0)
);

-- ---------------------------------------------------------------------
-- 6. Monte Carlo симулации
-- ---------------------------------------------------------------------
CREATE TABLE monte_carlo_runs (
    id             bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    backtest_id    bigint        NOT NULL REFERENCES backtests (id) ON DELETE CASCADE,
    simulations    integer       NOT NULL DEFAULT 1000,
    horizon_days   integer       NOT NULL DEFAULT 252,
    random_seed    bigint        NOT NULL,                 -- за възпроизводим резултат
    status         job_status    NOT NULL DEFAULT 'QUEUED',
    p5             numeric(20,2),
    p50            numeric(20,2),
    p95            numeric(20,2),
    prob_loss      numeric(8,6),
    histogram      jsonb,                                  -- {"bins":[...], "counts":[...]}
    error_message  text,
    created_at     timestamptz   NOT NULL DEFAULT now(),
    started_at     timestamptz,
    finished_at    timestamptz,
    CONSTRAINT ck_mc_simulations CHECK (simulations BETWEEN 100 AND 100000),
    CONSTRAINT ck_mc_horizon     CHECK (horizon_days BETWEEN 1 AND 3650),
    CONSTRAINT ck_mc_prob_loss   CHECK (prob_loss BETWEEN 0 AND 1),
    CONSTRAINT ck_mc_percentiles CHECK (p5 <= p50 AND p50 <= p95),
    CONSTRAINT ck_mc_result      CHECK (status <> 'DONE'
                                        OR (p5 IS NOT NULL AND p50 IS NOT NULL AND p95 IS NOT NULL
                                            AND prob_loss IS NOT NULL AND histogram IS NOT NULL)),
    CONSTRAINT ck_mc_lifecycle CHECK (
           (status = 'QUEUED'  AND started_at IS NULL     AND finished_at IS NULL)
        OR (status = 'RUNNING' AND started_at IS NOT NULL AND finished_at IS NULL)
        OR (status IN ('DONE', 'FAILED') AND started_at IS NOT NULL
            AND finished_at IS NOT NULL AND finished_at >= started_at)),
    CONSTRAINT ck_mc_error CHECK ((status = 'FAILED') = (error_message IS NOT NULL))
);
CREATE INDEX ix_mc_backtest ON monte_carlo_runs (backtest_id);
CREATE INDEX ix_mc_queue    ON monte_carlo_runs (created_at) WHERE status = 'QUEUED';

-- ---------------------------------------------------------------------
-- 7. Сравнения (M:N между сравнение и backtest)
-- ---------------------------------------------------------------------
CREATE TABLE comparisons (
    id          bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     bigint      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        varchar(80) NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_comparisons_id_user UNIQUE (id, user_id)
);
CREATE INDEX ix_comparisons_user ON comparisons (user_id);

CREATE TABLE comparison_items (
    comparison_id  bigint   NOT NULL,
    backtest_id    bigint   NOT NULL,
    user_id        bigint   NOT NULL,       -- служи само за проверката, че всичко е на един потребител
    position       smallint NOT NULL,       -- ред на показване и цвят в графиката
    PRIMARY KEY (comparison_id, backtest_id),
    CONSTRAINT uq_comparison_items_position UNIQUE (comparison_id, position),
    CONSTRAINT ck_comparison_items_position CHECK (position BETWEEN 1 AND 5),   -- най-много 5 в сравнение
    CONSTRAINT fk_comparison_items_comparison FOREIGN KEY (comparison_id, user_id)
        REFERENCES comparisons (id, user_id) ON DELETE CASCADE,
    CONSTRAINT fk_comparison_items_backtest FOREIGN KEY (backtest_id, user_id)
        REFERENCES backtests (id, user_id) ON DELETE CASCADE
);
CREATE INDEX ix_comparison_items_backtest ON comparison_items (backtest_id, user_id);

-- ---------------------------------------------------------------------
-- 8. Зареждане на цени (опашка + история)
-- ---------------------------------------------------------------------
CREATE TABLE ingestion_runs (
    id             bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    asset_id       bigint      NOT NULL REFERENCES assets (id) ON DELETE CASCADE,
    from_date      date        NOT NULL,
    to_date        date        NOT NULL,
    status         job_status  NOT NULL DEFAULT 'QUEUED',
    rows_inserted  integer,
    error_message  text,
    created_at     timestamptz NOT NULL DEFAULT now(),
    started_at     timestamptz,
    finished_at    timestamptz,
    CONSTRAINT ck_ingestion_period CHECK (from_date <= to_date),
    CONSTRAINT ck_ingestion_rows   CHECK (rows_inserted >= 0),
    CONSTRAINT ck_ingestion_lifecycle CHECK (
           (status = 'QUEUED'  AND started_at IS NULL     AND finished_at IS NULL)
        OR (status = 'RUNNING' AND started_at IS NOT NULL AND finished_at IS NULL)
        OR (status IN ('DONE', 'FAILED') AND started_at IS NOT NULL
            AND finished_at IS NOT NULL AND finished_at >= started_at)),
    CONSTRAINT ck_ingestion_error CHECK ((status = 'FAILED') = (error_message IS NOT NULL))
);
-- За един актив може да има най-много едно активно зареждане.
CREATE UNIQUE INDEX uq_ingestion_active ON ingestion_runs (asset_id) WHERE status IN ('QUEUED', 'RUNNING');
CREATE INDEX ix_ingestion_queue ON ingestion_runs (created_at) WHERE status = 'QUEUED';

-- ---------------------------------------------------------------------
-- 9. Тригер, функция за опашката и изглед
-- ---------------------------------------------------------------------
CREATE FUNCTION set_updated_at() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END $$;

CREATE TRIGGER trg_strategy_configs_updated_at
    BEFORE UPDATE ON strategy_configs
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Worker-ът взима най-старата чакаща задача. SKIP LOCKED прескача редовете,
-- заключени от друг worker, така че двама никога не взимат една и съща задача.
CREATE FUNCTION claim_next_backtest() RETURNS bigint LANGUAGE sql AS $$
    UPDATE backtests
    SET    status = 'RUNNING', started_at = now(), attempts = attempts + 1
    WHERE  id = (
        SELECT id FROM backtests
        WHERE  status = 'QUEUED'
        ORDER  BY created_at, id
        LIMIT  1
        FOR UPDATE SKIP LOCKED
    )
    RETURNING id;
$$;

-- Един ред на backtest с всичко нужно за списъка „История“ и за сравненията.
CREATE VIEW v_backtest_summary AS
SELECT b.id,
       b.user_id,
       a.symbol,
       a.type        AS asset_type,
       st.name       AS strategy_name,
       b.parameters,
       b.start_date,
       b.end_date,
       b.initial_capital,
       b.status,
       m.final_equity,
       m.total_return,
       m.cagr,
       m.max_drawdown,
       m.sharpe,
       m.trades_count,
       b.created_at
FROM   backtests b
JOIN   assets a          ON a.id = b.asset_id
JOIN   strategy_types st ON st.code = b.strategy_code
LEFT   JOIN backtest_metrics m ON m.backtest_id = b.id;
