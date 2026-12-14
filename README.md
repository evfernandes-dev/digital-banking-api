# Digital Banking API

Create accounts, check balances, deposit funds and withdraw money through
a Spring Boot REST API or the built-in web page.

## Run with Docker Compose

Copy the [example settings](.env.example) and change the passwords in `.env`
before starting the app and MySQL.

```sh
cp .env.example .env
# Edit .env
docker compose up --build
```

Open http://localhost:8081. Use `/contas` to create or list accounts and
`/contas/{id}` to check a balance. Post transactions to
`/contas/{id}/deposito` or `/contas/{id}/saque`.

For a local run with JDK 25 and MySQL 8.4, apply the
[schema](src/main/resources/db/schema.sql), set `DB_USERNAME` and
`DB_PASSWORD`, then run `./mvnw spring-boot:run`. On Windows, use `.\mvnw.cmd`.

## Tests

Run `./mvnw test` with JDK 25 and Docker running. Testcontainers starts
MySQL 8.4 to check that only one of two concurrent withdrawals of 80
succeeds when the initial balance is 100.

[MIT license](LICENSE)
