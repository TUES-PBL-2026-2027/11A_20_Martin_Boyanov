# База данни (PostgreSQL 16)

Описанието на модела е в [../docs/Phase1-Modeling.pdf](../docs/Phase1-Modeling.pdf).

| Файл | Кога се пуска |
|---|---|
| `schema.sql` | винаги първи: създава цялата схема |
| `seed.sql` | след `schema.sql`: каталогът на стратегиите |
| `tests.sql` | по желание, върху **празна** база след `seed.sql`: 28 проверки, накрая всичко се връща (`ROLLBACK`) |
| `demo-data.sql` | по желание: демо потребител, синтетичен актив DEMO и завършен backtest |
| `queries.sql` | по желание, след `demo-data.sql`: примерни заявки |

## Пускане с Docker (от папката на хранилището)

```bash
docker run -d --name stratlab-db -e POSTGRES_PASSWORD=dev -v "${PWD}/database:/db" postgres:16
docker exec stratlab-db psql -U postgres -c "CREATE DATABASE stratlab"
docker exec stratlab-db psql -U postgres -d stratlab -f /db/schema.sql -f /db/seed.sql
docker exec stratlab-db psql -U postgres -d stratlab -q -f /db/tests.sql
docker exec stratlab-db psql -U postgres -d stratlab -f /db/demo-data.sql -f /db/queries.sql
```

## Връзка с приложението

От Фаза 2 схемата се създава от Flyway при стартиране на Spring Boot приложението. `schema.sql` е копиран като `V1__init.sql`, а `seed.sql` като `V2__seed_strategy_types.sql` в [`backend/app/src/main/resources/db/migration`](../backend/app/src/main/resources/db/migration). Файловете тук остават като предадения модел от Фаза 1; всяка следваща промяна по схемата е нова миграция. Първата такава е `V3__claim_next_monte_carlo_run.sql`: опашката за Monte Carlo.
