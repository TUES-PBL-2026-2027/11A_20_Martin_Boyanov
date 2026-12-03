# StratLab: платформа за backtesting на инвестиционни стратегии

**Фаза 1: Plan (планиране)** · Мартин Боянов, 11А клас, № 20 · хранилище `11A_20_Martin_Boyanov` · 3.12.2026

📄 Документът за предаване: [docs/Phase1-Plan.pdf](docs/Phase1-Plan.pdf)

Проектът се оценява по **ООП**, **Бази данни**, **Виртуализация и облачни технологии** и **Разработка на софтуер**.

## 1. Идея

Много начинаещи инвеститори избират стратегия по усет: „ще купувам всеки месец“ или „ще купя, когато цената падне“. Те не знаят как би се справила тази стратегия в миналото и колко е рискова.

**StratLab** е уеб платформа, в която потребителят избира актив (акция, ETF или криптовалута), избира стратегия и настройва параметрите ѝ. Платформата я пуска върху реалните исторически цени (backtest) и показва:

- как би се променял капиталът ден по ден (крива на капитала);
- всички сделки, които стратегията би направила;
- метрики за доходност и риск;
- сравнение с други стратегии върху същия актив и период;
- **Monte Carlo прогноза**: вероятностно разпределение на възможните бъдещи резултати, вместо едно число.

**Целеви потребители:** начинаещи и аматьорски инвеститори, ученици и студенти, които учат финанси.

> Платформата е образователен инструмент. Не дава инвестиционни съвети и не извършва реална търговия.

## 2. Функционалности

| № | Функционалност | Приоритет |
|---|---|---|
| F1 | Регистрация и вход (имейл + парола, JWT) | MVP |
| F2 | Каталог с активи: търсене; добавяне на нов символ, след което се зарежда историята му | MVP |
| F3 | Автоматично ежедневно обновяване на цените на всички следени активи | MVP |
| F4 | Графика на историческата цена на актив | MVP |
| F5 | Готови стратегии с настройваеми параметри; запазване на конфигурации | MVP |
| F6 | Пускане на backtest (асинхронно: задачата влиза в опашка, а резултатът идва след няколко секунди) | MVP |
| F7 | Резултат: крива на капитала, графика на спадовете (drawdown), таблица със сделки, метрики | MVP |
| F8 | История на всички мои backtest-ове | MVP |
| F9 | Сравнение на 2–5 backtest-а на една графика и в една таблица | MVP |
| F10 | Monte Carlo прогноза върху завършен backtest | MVP |
| F11 | Експорт на резултатите в CSV | разширение |
| F12 | Портфейл от няколко актива в един backtest | разширение |

**Не влизат в обхвата:** реална търговия, връзка с брокер, intraday данни (под един ден), къси продажби и ливъридж.

### 2.1 Стратегии

| Код | Стратегия | Параметри | Логика |
|---|---|---|---|
| `BUY_AND_HOLD` | Купи и дръж | (няма) | Купува с целия капитал в първия ден и държи. Служи за еталон, с който се сравняват останалите. |
| `DCA` | Редовни вноски (Dollar-Cost Averaging) | сума, интервал в дни | Купува за фиксирана сума на всеки N дни, докато има наличен капитал. |
| `SMA_CROSSOVER` | Пресичане на пълзящи средни | бърз период (напр. 50), бавен период (напр. 200) | Купува, когато бързата средна пресече бавната отдолу нагоре, и продава при обратното пресичане. |
| `RSI_MEAN_REVERSION` | Връщане към средното по RSI | период (14), долен праг (30), горен праг (70) | Купува, когато RSI падне под долния праг (активът е „препродаден“), и продава над горния. |

Нова стратегия се добавя като нов клас и един ред регистрация. Двигателят не се променя (вижте раздел 5).

### 2.2 Правила на симулацията

- Цените са дневни (OHLCV: отваряне, най-висока, най-ниска, затваряне, обем).
- Решение, взето в ден *t*, се изпълнява на **цената на отваряне в ден t+1**. Така стратегията никога не „вижда бъдещето“ (избягва се т.нар. *look-ahead bias*).
- Само дълги позиции: купуване и продаване на нещо, което притежаваш. Позволени са дробни количества.
- Комисионна: процент от сделката или фиксирана сума на сделка.

### 2.3 Метрики

| Метрика | Формула / смисъл |
|---|---|
| Обща доходност | E<sub>край</sub> / E<sub>начало</sub> − 1 |
| CAGR (средногодишна доходност) | (E<sub>край</sub> / E<sub>начало</sub>)<sup>1/години</sup> − 1 |
| Максимален спад (Max drawdown) | най-големият спад от връх до дъно на кривата на капитала, в % |
| Волатилност | σ(дневни доходности) · √N, като N = 252 търговски дни за акции и 365 за крипто |
| Sharpe ratio | (средна дневна доходност − безрискова) / σ · √N; доходност на единица риск |
| Брой сделки, % печеливши | от таблицата със сделки |

### 2.4 Monte Carlo прогноза

Backtest-ът показва само **един** възможен път: този, който историята е изминала. Monte Carlo симулацията отговаря на въпроса *„какво би могло да стане, ако бъдещето прилича на миналото, но в различен ред?“*

1. От кривата на капитала се взимат дневните доходности на стратегията.
2. За хоризонт от H дни (например 252) се теглят случайно H доходности (с връщане, т.е. *bootstrap*) и се натрупват в един възможен бъдещ път.
3. Стъпка 2 се повтаря N пъти (по подразбиране 1 000).
4. Резултат: хистограма на крайния капитал, песимистичен (P5), медианен (P50) и оптимистичен (P95) сценарий и **вероятност за загуба**.

Ограничение: методът приема, че дневните доходности са независими и че миналото е представително за бъдещето. Платформата показва това предупреждение до резултата.

## 3. Технологии

| Слой | Технология | Защо |
|---|---|---|
| Бекенд | **Java 21**, **Spring Boot 3** (Web, Data JPA, Security, Actuator) | езикът от ООП; стабилна екосистема |
| Ядро (engine) | чист Java модул, без Spring | бизнес логиката се тества изолирано и не зависи от framework |
| Сборка | Maven (multi-module) | модули `engine` и `app` |
| База данни | **PostgreSQL 16**, миграции с **Flyway** | транзакции, партициониране, JSONB, `SKIP LOCKED` |
| Фронтенд | **Next.js** + **TypeScript**, Recharts за графиките | бърз UI; графики на кривата на капитала и на хистограмите |
| Данни за акции и ETF | **Tiingo** (безплатен акаунт, дневни исторически цени) | дълга история за дневни цени |
| Данни за крипто | **Binance** публично API (дневни свещи) | без ключ, данни 24/7 |
| Контейнери | **Docker**, Docker Compose (локално) | еднаква среда навсякъде |
| Облак | **Azure Container Apps**, Azure Container Registry, Azure Database for PostgreSQL | вижте раздел 7 |
| CI/CD | **GitHub Actions** | тестове и деплой при всеки merge |
| Тестове | JUnit 5, AssertJ, Testcontainers (истински PostgreSQL в тестовете) | |
| Документация на API | springdoc-openapi (Swagger UI) | |

## 4. Архитектура

```mermaid
flowchart TB
    U(["👤 Потребител (браузър)"])
    WEB["<b>web</b> · Next.js + TypeScript<br/>UI, графики, форми"]
    API["<b>api</b> · Spring Boot<br/>REST, вход (JWT), валидация"]
    WRK["<b>worker</b> · Spring Boot<br/>изпълнява backtest-ове<br/>и Monte Carlo"]
    ING["<b>ingest</b> · Spring Boot<br/>сваля нови цени всеки ден"]
    ENG[["<b>engine</b> (чисто Java, без Spring)<br/>стратегии · индикатори · портфейл<br/>метрики · Monte Carlo"]]
    DB[("<b>PostgreSQL</b><br/>данни + опашки със задачи")]
    EXT["<b>Външни API-та</b><br/>Tiingo (акции, ETF)<br/>Binance (крипто)"]

    U --> WEB
    WEB -->|HTTPS / JSON| API
    API -->|1. записва задача| DB
    DB -->|2. worker я взима| WRK
    WRK -.->|ползва| ENG
    API -.->|валидира параметри| ENG
    ING -->|UPSERT цени| DB
    EXT -->|дневни цени| ING
```

*Фигура 1. Логическа архитектура* · [PNG](docs/diagrams/01-architecture.png)

Системата има три изпълними компонента, които са **един и същ Spring Boot код, пуснат в различен режим** (Spring profile):

- **api**: обслужва фронтенда чрез REST. Валидира заявките и записва задачи в базата, но не изпълнява тежки изчисления.
- **worker**: взима чакащите задачи от базата, пуска backtest или Monte Carlo чрез `engine` и записва резултата.
- **ingest**: веднъж на ден сваля новите цени за всички следени активи.

Опашката от задачи е самата PostgreSQL база (таблици със статус `QUEUED`/`RUNNING`/`DONE`/`FAILED`). Така няма нужда от отделен message broker, а заключването с `FOR UPDATE SKIP LOCKED` гарантира, че два worker-а никога няма да вземат една и съща задача.

### 4.1 Поток при пускане на backtest

```mermaid
sequenceDiagram
    autonumber
    actor U as Потребител
    participant W as Web (Next.js)
    participant A as API (Spring Boot)
    participant D as PostgreSQL
    participant K as Worker
    participant E as engine

    U->>W: избира актив, стратегия,<br/>период, капитал
    W->>A: POST /api/backtests
    A->>A: валидира параметрите
    A->>D: INSERT backtests (status = QUEUED)
    A-->>W: 202 Accepted { id }
    loop на всеки 2 секунди
        W->>A: GET /api/backtests/{id}
        A-->>W: status
    end
    K->>D: SELECT … FOR UPDATE SKIP LOCKED<br/>UPDATE status = RUNNING
    K->>D: SELECT price_bars за периода
    K->>E: run(BacktestRequest)
    E-->>K: BacktestResult
    K->>D: в една транзакция: INSERT metrics,<br/>trades, equity_points, status = DONE
    W->>A: GET /api/backtests/{id}
    A-->>W: DONE + метрики, сделки, крива
    W-->>U: графика и таблица с резултати
```

*Фигура 2. Последователност при пускане на backtest* · [PNG](docs/diagrams/06-sequence.png)

### 4.2 REST API (основни endpoint-и)

| Метод | Път | Описание |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | регистрация, вход → JWT |
| GET | `/api/assets?query=` | търсене на активи |
| POST | `/api/assets` | добавяне на символ (стартира зареждане на историята) |
| GET | `/api/assets/{id}/bars?from=&to=` | исторически цени |
| GET | `/api/strategies` | налични стратегии и техните параметри |
| GET/POST/PUT/DELETE | `/api/strategy-configs` | запазени конфигурации |
| POST | `/api/backtests` | нов backtest → `202 Accepted` + id |
| GET | `/api/backtests`, `/api/backtests/{id}` | история, статус и резултат |
| GET | `/api/backtests/{id}/trades`, `/api/backtests/{id}/equity` | сделки, крива на капитала |
| POST | `/api/backtests/{id}/monte-carlo` | нова Monte Carlo симулация |
| GET | `/api/monte-carlo/{id}` | резултат от симулацията |
| POST/GET | `/api/comparisons`, `/api/comparisons/{id}` | сравнения |

Вътре в `app` модула кодът е разделен на слоеве: **Controller** (HTTP и DTO) → **Service** (бизнес логика, транзакции) → **Repository** (Spring Data JPA) → **Entity**.

## 5. ООП дизайн (модул `engine`)

`engine` е чист Java модул, който не знае нищо за HTTP, базата или Spring. Получава цени и стратегия и връща резултат. Затова може да се тества напълно с unit тестове. Клас диаграмите са във Фигури 3–5.

### 5.1 Принципи на ООП в проекта

| Принцип | Къде се вижда |
|---|---|
| **Капсулация** | `Portfolio` пази `cash` и `position` като `private`. Единственият начин да се промени състоянието е `execute(Order)`, който проверява дали има достатъчно пари и количество. |
| **Абстракция** | Двигателят работи само с интерфейси: `Strategy`, `Indicator`, `CommissionModel`, `Metric`, `MarketDataProvider`. |
| **Наследяване** | `AbstractStrategy` съдържа общата логика (обновяване на индикаторите, проверка дали са „готови“), а конкретните стратегии я наследяват. |
| **Полиморфизъм** | `BacktestEngine` вика `strategy.onBar(...)`, без да знае коя стратегия е. По същия начин `MetricsCalculator` обхожда `List<Metric>`, а ingest работи с всеки `MarketDataProvider`. |

### 5.2 Шаблони за дизайн

- **Strategy**: стратегиите, моделите на комисионна и източниците на данни са взаимозаменяеми реализации на интерфейс.
- **Template Method**: `AbstractStrategy.onBar()` дефинира реда на стъпките, а наследниците попълват само `decide()`.
- **Factory**: `StrategyFactory` създава стратегия по код (`"SMA_CROSSOVER"`) и параметри от базата.
- **Immutable value objects**: `Bar`, `Trade` и `BacktestRequest` са Java `record`-и.
- **Open/Closed принцип**: нова стратегия, метрика или източник на данни се добавя с нов клас, без промяна в двигателя.

```mermaid
classDiagram
    direction TB
    class StrategyFactory {
        -registry : Map~String, Supplier~
        +create(String code, StrategyParameters p) Strategy
        +available() List~StrategyDescriptor~
    }
    class Strategy {
        <<interface>>
        +getCode() String
        +getParameterSpecs() List~ParameterSpec~
        +onBar(Bar bar, StrategyContext ctx) void
    }
    class AbstractStrategy {
        <<abstract>>
        #params : StrategyParameters
        +onBar(Bar bar, StrategyContext ctx) void
        #indicators() List~Indicator~
        #decide(Bar bar, StrategyContext ctx)* void
    }
    class Indicator {
        <<interface>>
        +update(double price) void
        +isReady() boolean
        +value() double
    }
    class SimpleMovingAverage
    class ExponentialMovingAverage
    class RelativeStrengthIndex
    class BuyAndHoldStrategy
    class DcaStrategy {
        -intervalDays : int
        -amount : double
    }
    class SmaCrossoverStrategy {
        -fast : SimpleMovingAverage
        -slow : SimpleMovingAverage
    }
    class RsiMeanReversionStrategy {
        -rsi : RelativeStrengthIndex
        -oversold : double
        -overbought : double
    }
    StrategyFactory ..> Strategy : създава
    Strategy <|.. AbstractStrategy
    AbstractStrategy o-- "0..*" Indicator
    Indicator <|.. SimpleMovingAverage
    Indicator <|.. ExponentialMovingAverage
    Indicator <|.. RelativeStrengthIndex
    AbstractStrategy <|-- BuyAndHoldStrategy
    AbstractStrategy <|-- DcaStrategy
    AbstractStrategy <|-- SmaCrossoverStrategy
    AbstractStrategy <|-- RsiMeanReversionStrategy
```

*Фигура 3. Стратегии и индикатори* · [PNG](docs/diagrams/02-class-strategies.png)

```mermaid
classDiagram
    direction TB
    class BacktestEngine {
        +run(BacktestRequest req) BacktestResult
    }
    class StrategyContext {
        <<interface>>
        +portfolio() Portfolio
        +currentBar() Bar
        +submit(Order order) void
    }
    class BacktestRequest {
        <<record>>
        asset : Asset
        series : PriceSeries
        strategy : Strategy
        initialCapital : double
        commission : CommissionModel
    }
    class Portfolio {
        -cash : double
        -position : Position
        +execute(Order o, double price, LocalDate d) Trade
        +equity(double price) double
    }
    class Position {
        -quantity : double
        -averagePrice : double
    }
    class Order {
        -side : Side
        -quantity : double
        +buyWithCash(double amount)$ Order
        +sellAll()$ Order
    }
    class Trade {
        <<record>>
        date, side, price, quantity, commission
    }
    class CommissionModel {
        <<interface>>
        +calculate(double price, double qty) double
    }
    class PercentageCommission
    class FixedCommission
    class BacktestResult {
        -equityCurve : EquityCurve
        -trades : List~Trade~
        -metrics : Map~String, Double~
    }
    class EquityCurve {
        +points() List~EquityPoint~
        +dailyReturns() double[]
    }

    StrategyContext <|.. BacktestEngine
    BacktestEngine ..> BacktestRequest : приема
    BacktestEngine ..> BacktestResult : създава
    BacktestEngine *-- Portfolio
    Portfolio *-- Position
    Portfolio ..> Order : изпълнява
    Portfolio ..> Trade : създава
    BacktestRequest o-- CommissionModel
    CommissionModel <|.. PercentageCommission
    CommissionModel <|.. FixedCommission
    BacktestResult *-- EquityCurve
```

*Фигура 4. Двигател, портфейл и резултат* · [PNG](docs/diagrams/03-class-engine.png)

```mermaid
classDiagram
    direction TB
    class Metric {
        <<interface>>
        +name() String
        +calculate(BacktestResult r) double
    }
    class TotalReturn
    class Cagr
    class MaxDrawdown
    class SharpeRatio
    class Volatility
    class MetricsCalculator {
        -metrics : List~Metric~
        +calculateAll(BacktestResult r) Map~String, Double~
    }
    class MonteCarloSimulator {
        -random : RandomGenerator
        +simulate(EquityCurve c, int runs, int horizonDays) MonteCarloResult
    }
    class MonteCarloResult {
        -finalValues : double[]
        +percentile(double p) double
        +probabilityOfLoss() double
        +histogram(int bins) int[]
    }
    class MarketDataProvider {
        <<interface>>
        +supports(AssetType t) boolean
        +fetchDailyBars(String symbol, LocalDate from, LocalDate to) List~Bar~
    }
    class TiingoProvider
    class BinanceProvider
    class Bar {
        <<record>>
        date, open, high, low, close, volume
    }
    class AssetType {
        <<enumeration>>
        STOCK
        ETF
        CRYPTO
    }

    MetricsCalculator o-- "1..*" Metric
    Metric <|.. TotalReturn
    Metric <|.. Cagr
    Metric <|.. MaxDrawdown
    Metric <|.. SharpeRatio
    Metric <|.. Volatility
    MonteCarloSimulator ..> MonteCarloResult : създава
    MarketDataProvider <|.. TiingoProvider
    MarketDataProvider <|.. BinanceProvider
    MarketDataProvider ..> Bar : връща
    MarketDataProvider ..> AssetType
```

*Фигура 5. Метрики, Monte Carlo и източници на данни* · [PNG](docs/diagrams/04-class-analytics.png)

## 6. База данни

Схемата е във Фигура 6.

### 6.1 Основни решения

- **Нормализация до 3НФ.** Активите, стратегиите, конфигурациите и резултатите са в отделни таблици. Метриките на backtest са в отделна таблица с връзка 1:1.
- **`price_bars`** има съставен първичен ключ `(asset_id, bar_date)` и е **партиционирана по година** (declarative range partitioning). Заявка за период чете само нужните партиции. Цените са `numeric(18,8)`, защото крипто има много знаци след десетичната запетая.
- **Типове ENUM:** `asset_type`, `job_status`, `trade_side`.
- **Ограничения:** `CHECK (start_date < end_date)`, `CHECK (initial_capital > 0)`, `UNIQUE (symbol, data_source)`, `UNIQUE (email)`. Външните ключове към `trades`, `equity_points` и `backtest_metrics` са с `ON DELETE CASCADE`.
- **JSONB** за параметрите на стратегия. Различните стратегии имат различни параметри, а `strategy_types.parameter_schema` описва допустимите стойности, които приложението валидира.
- **Индекси:** `backtests (user_id, created_at DESC)` за историята; частичен индекс `backtests (created_at) WHERE status = 'QUEUED'` за опашката.
- **Изглед** `v_backtest_summary` обединява backtest, актив, стратегия и метрики за списъка с история и за сравненията.
- **Транзакции:** worker-ът записва метрики, сделки, крива и новия статус в **една транзакция**. Или се записва всичко, или нищо.
- **Миграции** с Flyway (`V1__init.sql`, `V2__...`), за да е схемата версионирана заедно с кода.

### 6.2 Опашка от задачи в PostgreSQL

```sql
UPDATE backtests
SET    status = 'RUNNING', started_at = now()
WHERE  id = (
    SELECT id FROM backtests
    WHERE  status = 'QUEUED'
    ORDER  BY created_at
    LIMIT  1
    FOR UPDATE SKIP LOCKED
)
RETURNING id;
```

`SKIP LOCKED` прескача редовете, които друг worker вече е заключил. Така няколко worker-а работят паралелно без конфликти.

```mermaid
erDiagram
    users ||--o{ strategy_configs : "създава"
    users ||--o{ backtests : "пуска"
    users ||--o{ comparisons : "има"
    strategy_types ||--o{ strategy_configs : "тип"
    strategy_configs ||--o{ backtests : "ползва се в"
    assets ||--o{ price_bars : "има цени"
    assets ||--o{ backtests : "тества се"
    assets ||--o{ ingestion_runs : "обновява се"
    backtests ||--o| backtest_metrics : "резултат"
    backtests ||--o{ trades : "сделки"
    backtests ||--o{ equity_points : "крива"
    backtests ||--o{ monte_carlo_runs : "симулации"
    backtests ||--o{ comparison_items : "участва"
    comparisons ||--|{ comparison_items : "съдържа"

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar display_name
        timestamptz created_at
    }
    assets {
        bigint id PK
        varchar symbol
        varchar name
        asset_type type "STOCK | ETF | CRYPTO"
        varchar currency
        varchar data_source "UK(symbol, data_source)"
    }
    price_bars {
        bigint asset_id PK,FK
        date bar_date PK "партиции по година"
        numeric open
        numeric high
        numeric low
        numeric close
        numeric volume
    }
    strategy_types {
        varchar code PK "SMA_CROSSOVER ..."
        varchar name
        text description
        jsonb parameter_schema
    }
    strategy_configs {
        bigint id PK
        bigint user_id FK
        varchar strategy_code FK
        varchar name
        jsonb parameters
        timestamptz created_at
    }
    backtests {
        bigint id PK
        bigint user_id FK
        bigint strategy_config_id FK
        bigint asset_id FK
        date start_date "CHECK start < end"
        date end_date
        numeric initial_capital "CHECK > 0"
        numeric commission_pct
        job_status status "QUEUED | RUNNING | DONE | FAILED"
        timestamptz created_at
        timestamptz started_at
        timestamptz finished_at
        text error_message
    }
    backtest_metrics {
        bigint backtest_id PK,FK
        numeric total_return
        numeric cagr
        numeric max_drawdown
        numeric sharpe
        numeric volatility
        int trades_count
        numeric win_rate
    }
    trades {
        bigint id PK
        bigint backtest_id FK
        date trade_date
        trade_side side "BUY | SELL"
        numeric price
        numeric quantity
        numeric commission
    }
    equity_points {
        bigint backtest_id PK,FK
        date point_date PK
        numeric equity
    }
    monte_carlo_runs {
        bigint id PK
        bigint backtest_id FK
        int simulations
        int horizon_days
        job_status status
        numeric p5
        numeric p50
        numeric p95
        numeric prob_loss
        jsonb histogram
    }
    comparisons {
        bigint id PK
        bigint user_id FK
        varchar name
        timestamptz created_at
    }
    comparison_items {
        bigint comparison_id PK,FK
        bigint backtest_id PK,FK
    }
    ingestion_runs {
        bigint id PK
        bigint asset_id FK
        job_status status
        date from_date
        date to_date
        int rows_inserted
        timestamptz started_at
        timestamptz finished_at
    }
```

*Фигура 6. ER диаграма (PostgreSQL)* · [PNG](docs/diagrams/05-er.png)

## 7. Виртуализация и облак

```mermaid
flowchart TB
    DEV(["💻 Разработчик"]) -- "git push / PR" --> GH["GitHub хранилище<br/>11A_20_Martin_Boyanov"]
    GH --> GA["GitHub Actions<br/>build → тестове → Docker образи"]
    GA -- "docker push" --> ACR["Azure Container Registry"]

    subgraph AZ["Azure (абонамент Azure for Students)"]
        ACR
        subgraph CAE["Azure Container Apps среда"]
            CW["web<br/>Next.js контейнер<br/>публичен HTTPS"]
            CA["api<br/>Spring Boot контейнер<br/>1–3 реплики, по HTTP натоварване"]
            CK["worker<br/>Spring Boot контейнер<br/>0–N реплики, по брой чакащи задачи"]
            CJ["ingest<br/>Container Apps Job<br/>cron: всеки ден в 06:00"]
        end
        PG[("Azure Database for PostgreSQL<br/>Flexible Server")]
        LA["Log Analytics<br/>логове и метрики"]
    end

    ACR -. "pull образи" .-> CAE
    USER(["👤 Потребител"]) --> CW
    CW --> CA
    CA --> PG
    CK --> PG
    CJ --> PG
    CJ --> EXT["Tiingo / Binance"]
    CAE -.-> LA
```

*Фигура 7. Деплой в Azure* · [PNG](docs/diagrams/07-deployment.png)

### 7.1 Контейнери

- Всеки компонент има **Dockerfile с multi-stage build**. За Java първият етап билдва с Maven, а финалният образ съдържа само JRE (`eclipse-temurin`) и `.jar` файла. За Next.js се ползва `standalone` изходът.
- Локално цялата система се пуска с една команда, **`docker compose up`**: web, api, worker и postgres, с volume за данните на базата.
- Конфигурацията идва от environment променливи (12-factor), а не е записана в кода.

### 7.2 Azure

| Ресурс | Роля |
|---|---|
| **Azure Container Registry** | съхранява Docker образите, качени от CI |
| **Container Apps: web** | публичен HTTPS вход към фронтенда |
| **Container Apps: api** | 1–3 реплики; скалира се по брой HTTP заявки |
| **Container Apps: worker** | 0–N реплики; скалира се по брой чакащи задачи (KEDA правило с PostgreSQL заявка). Когато няма задачи, спира до 0 реплики и не харчи ресурси. |
| **Container Apps Job: ingest** | пуска се по график (cron) веднъж на ден |
| **Azure Database for PostgreSQL – Flexible Server** | управлявана база с автоматични backup-и |
| **Log Analytics** | централизирани логове и метрики |
| Secrets в Container Apps | парола на базата, API ключ за Tiingo, JWT ключ |

- **Health проверки:** Spring Actuator (`/actuator/health/liveness` и `/readiness`) се ползва за liveness и readiness probes, така че Container Apps рестартира неработещ контейнер.
- **Infrastructure as Code:** ресурсите се описват с **Bicep** шаблони в `infra/`, за да може средата да се пресъздаде от нулата.
- **Виртуализация:** контейнерите споделят ядрото на хоста и затова стартират за секунди, за разлика от виртуалните машини. Azure Container Apps работи върху управляван Kubernetes, така че скалирането и рестартирането се поемат от платформата.

## 8. Процес на разработка

- **Планиране:** GitHub Projects (Kanban: Backlog → In progress → Review → Done). Всяка функционалност F1–F12 е issue, групирани в milestones по фази.
- **Git:** `main` е защитен. Работата върви в клонове `feature/F6-run-backtest`, `fix/...` и влиза чрез Pull Request само след зелен CI. Commit съобщенията следват Conventional Commits (`feat:`, `fix:`, `docs:`).
- **CI (GitHub Actions) при всеки PR:** `mvn verify` (компилация, unit и интеграционни тестове с Testcontainers, JaCoCo покритие), за фронтенда lint + type check + build, и build на Docker образите.
- **CD при merge в `main`:** образите се качват в ACR и Container Apps се обновяват към новата версия.
- **Тестове:**
  - unit тестове на `engine` с ръчно направени ценови серии с предварително известен резултат. Пример: Buy & Hold върху цени 100 → 110 с 0,1% комисионна трябва да даде точно очакваната доходност;
  - тест, че нито една стратегия не може да ползва бъдеща цена (look-ahead);
  - интеграционни тестове на репозиториите и REST API върху истински PostgreSQL;
  - цел: ≥ 80% покритие на `engine`.
- **Качество на кода:** Spotless/Checkstyle за Java, ESLint + Prettier за TypeScript.
- **Документация:** README, Swagger UI за API-то, диаграмите в `docs/`.

### 8.1 Структура на хранилището

```text
11A_20_Martin_Boyanov/
├── backend/
│   ├── engine/          # чисто Java ядро (стратегии, метрики, Monte Carlo)
│   └── app/             # Spring Boot: api / worker / ingest, JPA, Flyway
├── frontend/            # Next.js + TypeScript
├── infra/               # docker-compose.yml, Bicep шаблони за Azure
├── docs/                # този план, диаграми (Mermaid + PNG)
└── .github/workflows/   # CI/CD
```

### 8.2 Етапи

| Етап | Съдържание |
|---|---|
| M1 | Хранилище, структура, CI, Docker Compose, схема на базата (Flyway V1) |
| M2 | Източници на данни (Tiingo, Binance), ingest, F2–F4 |
| M3 | `engine`: портфейл, стратегии, индикатори, метрики + unit тестове |
| M4 | API, worker, опашка от задачи, вход; уеб страници за backtest и резултати (F1, F5–F8) |
| M5 | Сравнение и Monte Carlo (F9, F10) |
| M6 | Деплой в Azure Container Apps, скалиране, логове; полиране и документация |

## 9. Рискове

| Риск | Мярка |
|---|---|
| Лимити на безплатните API за данни | цените се свалят веднъж и се пазят в базата; ingest обновява само следените активи и само новите дни |
| Look-ahead bias (стратегия, която „вижда бъдещето“) | изпълнение на следващия ден при отваряне + специален тест |
| Survivorship bias и overfitting (пренагласяне на параметрите към миналото) | предупреждение в UI; Monte Carlo показва несигурността, а не една точна прогноза |
| Разходи в Azure | worker спира до 0 реплики, когато няма задачи; най-малкият клас за базата; бюджетен alert |
| Ограничено време | първо MVP (F1–F10), разширенията са по желание |
