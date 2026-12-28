# StratLab: платформа за backtesting на инвестиционни стратегии

**Фаза 2: бизнес логика и база данни** · Мартин Боянов, 11А клас, № 20 · хранилище `11A_20_Martin_Boyanov` · 28.12.2026

➡️ Какво е готово и как се пуска: **[раздел 10, Фаза 2](#10-фаза-2-бизнес-логика-и-база-данни)**. Раздели 1–9 са планът от Фаза 1; диаграмите в раздел 5 са обновени според кода.

📄 Предадени документи:
- Фаза 1: Plan (планиране): [docs/Phase1-Plan.pdf](docs/Phase1-Plan.pdf)
- Фаза 1: Plan (моделиране на базата данни): [docs/Phase1-Modeling.pdf](docs/Phase1-Modeling.pdf) + SQL в [`database/`](database/)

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
| CAGR (средногодишна доходност) | (E<sub>край</sub> / E<sub>начало</sub>)<sup>1/години</sup> − 1; за период под една година е равна на общата доходност |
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
| **Капсулация** | `Portfolio` пази `cash` и `position` като `private`. Единственият начин да се промени състоянието е `execute(...)`, който проверява дали има достатъчно пари и количество. Стратегиите виждат портфейла само през `PortfolioView`, който е за четене. |
| **Абстракция** | Двигателят работи само с интерфейси: `Strategy`, `Indicator`, `CommissionModel`, `Metric`, `MarketDataProvider`. |
| **Наследяване** | `AbstractStrategy` съдържа общата логика (обновяване на индикаторите, проверка дали са „готови“), а конкретните стратегии я наследяват. |
| **Полиморфизъм** | `BacktestEngine` вика `strategy.onBar(...)`, без да знае коя стратегия е. По същия начин `MetricsCalculator` обхожда `List<Metric>`, а ingest работи с всеки `MarketDataProvider`. |

### 5.2 Шаблони за дизайн

- **Strategy**: стратегиите, моделите на комисионна и източниците на данни са взаимозаменяеми реализации на интерфейс.
- **Template Method**: `AbstractStrategy.onBar()` дефинира реда на стъпките, а наследниците попълват само `decide()`.
- **Factory**: `StrategyFactory` създава стратегия по код (`"SMA_CROSSOVER"`) и параметри от базата.
- **Immutable value objects**: `Bar`, `Trade`, `BacktestRequest` и `BacktestResult` са Java `record`-и.
- **Open/Closed принцип**: нова стратегия, метрика или източник на данни се добавя с нов клас, без промяна в двигателя.

```mermaid
classDiagram
    direction TB
    class StrategyFactory {
        -registry : Map~String, Function~
        +create(String code, StrategyParameters p) Strategy
        +available() List~StrategyDescriptor~
    }
    class StrategyDescriptor {
        <<record>>
        code : String
        parameters : List~ParameterSpec~
    }
    class Strategy {
        <<interface>>
        +getCode() String
        +getParameterSpecs() List~ParameterSpec~
        +getParameters() StrategyParameters
        +onBar(Bar bar, StrategyContext ctx) void
    }
    class ParameterSpec {
        <<record>>
        name, type, min, max, defaultValue
        +validate(double value) void
    }
    class StrategyParameters {
        -values : Map~String, Double~
        +of(Map values)$ StrategyParameters
        +getInt(String name) int
        +getDouble(String name) double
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
    class BuyAndHoldStrategy {
        -ordered : boolean
    }
    class DcaStrategy {
        -amount : double
        -intervalDays : int
        -nextPurchase : LocalDate
    }
    class SmaCrossoverStrategy {
        -fast : SimpleMovingAverage
        -slow : SimpleMovingAverage
        -previousSide : int
    }
    class RsiMeanReversionStrategy {
        -rsi : RelativeStrengthIndex
        -oversold : double
        -overbought : double
    }
    StrategyFactory ..> Strategy : създава
    StrategyFactory ..> StrategyDescriptor : описва
    Strategy ..> ParameterSpec
    Strategy <|.. AbstractStrategy
    AbstractStrategy *-- StrategyParameters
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
    class Run {
        <<вътрешен клас>>
        -pending : List~Order~
        ~execute() BacktestResult
    }
    class StrategyContext {
        <<interface>>
        +portfolio() PortfolioView
        +currentBar() Bar
        +submit(Order order) void
    }
    class BacktestRequest {
        <<record>>
        assetType : AssetType
        series : PriceSeries
        strategy : Strategy
        initialCapital : double
        commission : CommissionModel
    }
    class PriceSeries {
        -bars : List~Bar~
        +bars() List~Bar~
        +size() int
    }
    class PortfolioView {
        <<interface>>
        +cash() double
        +position() Position
        +equity(double price) double
    }
    class Portfolio {
        -cash : double
        -position : Position
        +execute(Order o, double price, LocalDate d) Trade
    }
    class Position {
        -quantity : double
        -averagePrice : double
        +isOpen() boolean
    }
    class Order {
        -side : Side
        -cashAmount : double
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
        +affordableQuantity(double price, double cash) double
    }
    class PercentageCommission
    class FixedCommission
    class BacktestResult {
        <<record>>
        assetType : AssetType
        equityCurve : EquityCurve
        trades : List~Trade~
    }
    class EquityCurve {
        +points() List~EquityPoint~
        +dailyReturns() double[]
    }

    BacktestEngine ..> BacktestRequest : приема
    BacktestEngine ..> Run : по един за backtest
    StrategyContext <|.. Run
    Run ..> BacktestResult : създава
    Run *-- Portfolio
    PortfolioView <|.. Portfolio
    Portfolio *-- Position
    Portfolio ..> Order : изпълнява
    Portfolio ..> Trade : създава
    Portfolio o-- CommissionModel
    BacktestRequest o-- PriceSeries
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
        +calculate(BacktestResult r) OptionalDouble
    }
    class TotalReturn
    class Cagr
    class MaxDrawdown
    class Volatility
    class SharpeRatio
    class WinRate
    class MetricsCalculator {
        -metrics : List~Metric~
        +standard()$ MetricsCalculator
        +calculateAll(BacktestResult r) Map~String, Double~
    }
    class MonteCarloSimulator {
        -seed : long
        +simulate(EquityCurve c, int runs, int horizonDays) MonteCarloResult
    }
    class MonteCarloResult {
        -initialEquity : double
        -finalValues : double[]
        +percentile(double p) double
        +probabilityOfLoss() double
        +histogram(int bins) Histogram
    }
    class Histogram {
        <<record>>
        bins : List~Double~
        counts : List~Integer~
    }
    class MarketDataProvider {
        <<следваща фаза>>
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
        +tradingDaysPerYear() int
    }

    MetricsCalculator o-- "1..*" Metric
    Metric <|.. TotalReturn
    Metric <|.. Cagr
    Metric <|.. MaxDrawdown
    Metric <|.. Volatility
    Metric <|.. SharpeRatio
    Metric <|.. WinRate
    MonteCarloSimulator ..> MonteCarloResult : създава
    MonteCarloResult ..> Histogram : създава
    MarketDataProvider <|.. TiingoProvider
    MarketDataProvider <|.. BinanceProvider
    MarketDataProvider ..> Bar : връща
    MarketDataProvider ..> AssetType
```

*Фигура 5. Метрики, Monte Carlo и източници на данни (`MarketDataProvider` е за следващата фаза)* · [PNG](docs/diagrams/04-class-analytics.png)

## 6. База данни

Пълният модел е в **[docs/Phase1-Modeling.pdf](docs/Phase1-Modeling.pdf)**: концептуален E/R модел, релационна схема, речник на данните, ограничения, нормализация, индекси и уточненията спрямо плана. Схемата е реализирана като SQL в [`database/`](database/) и е проверена върху PostgreSQL 16.

![Концептуален E/R модел](docs/diagrams/08-er-conceptual.png)

*Фигура 6а. Концептуален E/R модел (нотация на Чен)*

![Релационна схема](docs/diagrams/09-er-relational.png)

*Фигура 6б. Релационна схема (13 таблици)*

| Файл | Съдържание |
|---|---|
| [`database/schema.sql`](database/schema.sql) | типове, таблици, ограничения, индекси, тригер, функцията за опашката и изглед (от Фаза 2 е Flyway миграция `V1`) |
| [`database/seed.sql`](database/seed.sql) | каталогът на стратегиите (от Фаза 2 е Flyway миграция `V2`) |
| [`database/tests.sql`](database/tests.sql) | 28 автоматични проверки на ограниченията |
| [`database/demo-data.sql`](database/demo-data.sql) | синтетични демо данни |
| [`database/queries.sql`](database/queries.sql) | примерни заявки на приложението |

Основни решения: `price_bars` е партиционирана по година; опашката от задачи е в PostgreSQL (`FOR UPDATE SKIP LOCKED`); собствеността се пази от съставни външни ключове `(id, user_id)`; backtest-ът пази снимка на параметрите, с които е пуснат.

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

## 10. Фаза 2: бизнес логика и база данни

### 10.1 Какво е готово

| Част | Съдържание |
|---|---|
| Индикатори и стратегии | SMA, EMA, RSI; четирите стратегии от раздел 2.1; проверка на параметрите |
| Двигател | симулация ден по ден, комисионни, крива на капитала, без look-ahead |
| Метрики и Monte Carlo | шестте метрики от раздел 2.3; bootstrap прогноза с повторяем резултат |
| База данни | Flyway миграции `V1`–`V3`, JPA същности за 13-те таблици, репозитории |
| Услуги | нов backtest, история и резултати, запазени настройки, сравнения, заявки за Monte Carlo |
| Worker | изпълнява задачите от опашката в PostgreSQL; може да работят няколко едновременно |

**За следващите фази:** REST API и вход с JWT, фронтенд, сваляне на цени от Tiingo и Binance, деплой в Azure.

### 10.2 Структура на кода

```text
backend/
├── engine/                    # чиста Java 21, без Spring и без база
│   └── com.stratlab.engine
│       ├── marketdata         # Bar, PriceSeries, AssetType
│       ├── indicator          # SMA, EMA, RSI
│       ├── strategy           # Strategy, AbstractStrategy, StrategyFactory
│       ├── portfolio          # Portfolio, Order, Trade
│       ├── commission         # процент или фиксирана сума
│       ├── backtest           # BacktestEngine, EquityCurve
│       ├── metrics            # Metric и MetricsCalculator
│       └── montecarlo         # MonteCarloSimulator
└── app/                       # Spring Boot
    ├── com.stratlab.app
    │   ├── entity             # JPA същности, по една за таблица
    │   ├── repository         # Spring Data репозитории
    │   ├── service            # проверки и бизнес правила
    │   └── worker             # опашката и изпълнението
    └── resources/db/migration # V1 схема, V2 каталог, V3 опашка за Monte Carlo
```

### 10.3 Как се изпълнява една задача

1. `BacktestService.submit` проверява стратегията, периода, капитала и комисионната и записва задачата като `QUEUED`.
2. Worker-ът я взима с `claim_next_backtest()`. Заради `FOR UPDATE SKIP LOCKED` друг worker не може да вземе същата.
3. Чете цените и пуска `engine` извън транзакция, за да не държи връзка с базата, докато смята.
4. Записва метрики, сделки, крива и статус `DONE` в **една** транзакция. При грешка не остава половин резултат, а статусът е `FAILED` със съобщение.

Monte Carlo минава по същия път: `JobProcessor` е общ, а се сменят само опашката и изчислението.

```mermaid
classDiagram
    direction TB
    class BacktestService {
        +submit(Long userId, NewBacktest request) BacktestEntity
        +history(Long userId) List~BacktestEntity~
        +metrics(Long userId, Long id) Optional~BacktestMetricsEntity~
    }
    class MonteCarloService {
        +submit(userId, backtestId, simulations, horizonDays, seed) MonteCarloRunEntity
    }
    class StrategyConfigService {
        +create(userId, code, name, params) StrategyConfigEntity
        +update(...) StrategyConfigEntity
        +delete(userId, id) void
    }
    class ComparisonService {
        +create(userId, name, backtestIds) ComparisonEntity
    }
    class StrategyValidator {
        ~validate(String code, Map parameters) Map
    }
    class Database["PostgreSQL"] {
        backtests
        monte_carlo_runs
        strategy_configs
        comparisons
    }
    class Worker {
        <<profile worker>>
        -processors : List~JobProcessor~
        ~run() void
    }
    class JobProcessor["JobProcessor#lt;I, O#gt;"] {
        -queue : JobQueue
        -computation : Function
        ~processNext() boolean
    }
    class JobQueue["JobQueue#lt;I, O#gt;"] {
        <<interface>>
        +claim() Optional~Long~
        +load(Long id) I
        +complete(Long id, O result) void
        +fail(Long id, String message) void
    }
    class BacktestQueue
    class MonteCarloQueue

    BacktestService ..> StrategyValidator
    StrategyConfigService ..> StrategyValidator
    BacktestService ..> Database : QUEUED
    MonteCarloService ..> Database : QUEUED
    StrategyConfigService ..> Database
    ComparisonService ..> Database
    Worker o-- "2" JobProcessor
    JobProcessor o-- JobQueue
    JobQueue <|.. BacktestQueue
    JobQueue <|.. MonteCarloQueue
    BacktestQueue ..> Database : RUNNING, DONE, FAILED
    MonteCarloQueue ..> Database : RUNNING, DONE, FAILED
```

*Фигура 8. Услуги и worker* · [PNG](docs/diagrams/10-class-app.png)

### 10.4 Пускане

Нужни са JDK 21 или по-нов, Maven 3.9 и Docker. Командите се пускат от главната папка на хранилището.

```bash
docker compose -f infra/docker-compose.yml up -d
mvn -f backend/pom.xml package
java -jar backend/app/target/stratlab-app-0.1.0-SNAPSHOT.jar
```

Без profile приложението само прилага миграциите и спира, защото REST API още няма. След това се зареждат демо данните и се пуска worker-ът, който изпълнява чакащия SMA backtest от тях:

```bash
docker compose -f infra/docker-compose.yml cp database/demo-data.sql postgres:/tmp/demo-data.sql
docker compose -f infra/docker-compose.yml exec postgres psql -U stratlab -d stratlab -f /tmp/demo-data.sql
java -jar backend/app/target/stratlab-app-0.1.0-SNAPSHOT.jar --spring.profiles.active=worker
```

Worker-ът работи, докато не бъде спрян с Ctrl+C. Резултатът се вижда с:

```bash
docker compose -f infra/docker-compose.yml exec postgres psql -U stratlab -d stratlab -c "SELECT strategy_name, status, total_return, sharpe FROM v_backtest_summary"
```

Ако порт 5432 е зает, преди първата команда се задава друг. В PowerShell:

```powershell
$env:DB_PORT = "5433"
$env:DB_URL = "jdbc:postgresql://localhost:5433/stratlab"
```

### 10.5 Тестове

```bash
mvn -f backend/pom.xml -pl engine verify   # само engine, без Docker
mvn -f backend/pom.xml verify              # всичко; иска работещ Docker (Testcontainers)
```

По-важните проверки:

- **Look-ahead** (`LookAheadTest`): за всеки ден всички цени след отварянето му се сменят, а сделките и капиталът дотогава трябва да останат същите. Пуска се за четирите стратегии.
- **Съвпадение с базата** (`DemoDataTest`): Buy & Hold върху `demo-data.sql` дава същите метрики, сделка и крива като SQL-а там.
- **Опашка** (`JobQueueTest`): два worker-а не взимат една и съща задача, а при грешка не остава частичен резултат.
- **Каталог** (`StrategyCatalogTest`): параметрите в `strategy_types` съвпадат с тези в `engine`.
