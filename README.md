# Digital Banking API

Simple REST API to create bank accounts, check balances, deposit and withdraw. A basic web page is served by Spring Boot.

## Stack

Java 25 · Spring Boot 4 · Spring Data JPA · MySQL 8 · JUnit 5 · Mockito

## Docker

Requirements: Docker and Docker Compose.

```bash
cp .env.example .env
docker compose up --build
```

Open http://localhost:8081. To reset the database, run `docker compose down -v`.

## Endpoints

`POST /contas`, `GET /contas`, `GET /contas/{id}`, `POST /contas/{id}/deposito`, `POST /contas/{id}/saque`

## Tests

```powershell
.\mvnw.cmd test
```
