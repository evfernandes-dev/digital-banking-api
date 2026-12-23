# Digital Banking API

[![CI](https://github.com/evfernandes-dev/digital-banking-api/actions/workflows/ci.yml/badge.svg)](https://github.com/evfernandes-dev/digital-banking-api/actions/workflows/ci.yml)

REST API for bank accounts: open an account, deposit, withdraw, transfer between accounts and read a paginated statement. Spring Boot also serves a small web page.

> Study project. There is no authentication: anyone who reaches the port can read and move money in every account. Run it only on your machine.

## Stack

`Java 25` · `Spring Boot 4` · `Spring Data JPA` · `MySQL 8.4` · `Flyway` · `JUnit 5` · `Mockito` · `Testcontainers` · `Docker`

## Design decisions

- **Money is `BigDecimal` / `DECIMAL(19,2)`**, never `double`. Request values accept at most two decimal places.
- **Every balance change is written to an append-only ledger** (`movimentacoes`) with the balance right after the operation, so a statement can be checked line by line.
- **Pessimistic locking** (`SELECT ... FOR UPDATE`) on every balance change. A transfer locks both accounts **always in ascending id order**, so `A -> B` and `B -> A` running at the same time cannot deadlock.
- **The database is the second line of defense**: a `CHECK (saldo >= 0)` constraint rejects a negative balance even if a bug gets past the service.
- **Schema is versioned with Flyway** and Hibernate only validates it (`ddl-auto=validate`).
- **The service layer does not know HTTP**: it throws domain exceptions and `GlobalExceptionHandler` maps them to status codes.

## Run

```bash
cp .env.example .env
docker compose up --build
```

Open http://localhost:8081.

Without Docker: start a MySQL 8 server, set `DB_USERNAME` and `DB_PASSWORD`, and run `./mvnw spring-boot:run` (on Windows, `.\mvnw.cmd`). Flyway creates the tables on startup. A database created with the old `schema.sql` is picked up as baseline V1 and only receives the new migrations.

## Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/contas` | Open an account (`{"titular": "Ana"}`) |
| `GET` | `/contas?pagina=0&tamanho=20` | List accounts by id, page size up to 100 |
| `GET` | `/contas/{id}` | Get one account |
| `POST` | `/contas/{id}/deposito` | Deposit (`{"valor": 50.00}`) |
| `POST` | `/contas/{id}/saque` | Withdraw (`{"valor": 20.00}`) |
| `POST` | `/transferencias` | Transfer (`{"origemId": 1, "destinoId": 2, "valor": 30.00}`) |
| `GET` | `/contas/{id}/extrato?pagina=0&tamanho=20` | Statement, newest first, page size up to 100 |

Errors return `{"status": ..., "mensagem": "..."}`:

| Status | When |
|---|---|
| `400` | Invalid body (malformed JSON, missing field, value ≤ 0, more than two decimals) or a non-numeric id |
| `404` | Account not found |
| `409` | Insufficient balance |
| `422` | Transfer to the same account |

```bash
curl -X POST localhost:8081/transferencias \
  -H 'Content-Type: application/json' \
  -d '{"origemId": 1, "destinoId": 2, "valor": 30.00}'
```

## Tests

```bash
./mvnw test
```

Docker must be running: integration tests start a real MySQL 8.4 with Testcontainers.

| Layer | What it covers |
|---|---|
| Unit (Mockito) | Balance rules, ledger entries, lock order, page size limit |
| Web (`@WebMvcTest`) | Status codes, validation messages, JSON shape |
| Integration (MySQL) | Flyway migrations, statement, `CHECK` constraint, failed transfer leaves no trace |
| Concurrency (MySQL) | 10 simultaneous withdrawals of 20.00 on 100.00: exactly 5 succeed and the balance ends at 0.00. 40 crossed transfers A ↔ B: none fails, the total stays 200.00 |

The crossed-transfer test was checked against the bug it guards: locking origin then destination (without ordering by id) makes MySQL abort transactions with `Deadlock found when trying to get lock`, and the test fails.

## License

MIT. See [LICENSE](LICENSE).
