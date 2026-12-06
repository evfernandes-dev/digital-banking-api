# Digital Banking API

REST API to create bank accounts, check balances, deposit and withdraw. Spring Boot also serves a small web page.

## Stack

`Java 25` · `Spring Boot 4` · `Spring Data JPA` · `MySQL 8` · `JUnit 5` · `Mockito` · `Docker`

## Run

```bash
cp .env.example .env
docker compose up --build
```

Open http://localhost:8081.

Without Docker: create the database with `src/main/resources/db/schema.sql`, set `DB_USERNAME` and `DB_PASSWORD`, and run `./mvnw spring-boot:run` (on Windows, `.\mvnw.cmd`).

## Endpoints

`POST /contas` · `GET /contas` · `GET /contas/{id}` · `POST /contas/{id}/deposito` · `POST /contas/{id}/saque`

## Tests

```bash
./mvnw test
```

## License

MIT. See [LICENSE](LICENSE).
