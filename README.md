# MySawit - Kebun Service

Backend for managing palm oil plantations (*kebun*). It is one of the services in MySawit, our group project for Advanced Programming at Fasilkom UI. Other services handle users, harvests, deliveries and payments.

Built with Java 21, Spring Boot 3, PostgreSQL and plain SQL through `JdbcTemplate`.

## What it does

- Create, search, update and delete kebun
- Reject a kebun whose area overlaps with another one
- Assign a mandor (supervisor) and supir (truck drivers) to a kebun, and move them to another
- Tell the other services which kebun a mandor or supir works at

Some rules from the project brief:

- A kebun code can't change after it is created.
- A kebun can't be deleted while it still has a mandor.
- A mandor or supir can't just be removed from a kebun. They have to be moved to another one in the same request.
- Only Admin Utama can change data. Other logged-in users can only read.

## Finding your way around

| Package | Contents |
|---|---|
| `controller` | REST endpoints |
| `service` | Business rules and transactions, start with `KebunService` |
| `model` | `Kebun`, including its validation and the overlap check |
| `repository` | All SQL queries, the tables are in `schema.sql` |
| `integration` | Calls to the auth and harvest (Hasil Panen) services |
| `security` | JWT check for users, shared token for other services |

## Two decisions worth explaining

**Overlapping kebun created at the same time.** Checking for overlap and then inserting is not safe by itself, because two requests can both check before either one inserts. `create` and `update` therefore take a PostgreSQL advisory lock first. The transaction uses `READ COMMITTED`, not `SERIALIZABLE`: with `SERIALIZABLE` the snapshot is taken before the lock is granted, so the second request checks old data and fails with a serialization error. `KebunDatabaseTest` covers this with 8 parallel requests.

**Telling Hasil Panen about a new mandor.** The call is sent after the database transaction commits. If it fails, the assignment stays and the failure is logged. Hasil Panen can still ask through the internal endpoint.

## Running it

You need Java 21 and Docker.

```bash
docker compose up -d
cp .env.example .env      # then fill in JWT_SECRET and AUTH_INTERNAL_API_TOKEN
./gradlew bootRun
```

The service runs on http://localhost:8081. Assigning people also needs the auth service, because that is where user roles are checked.

## Tests

```bash
./gradlew test
```

The database tests are skipped unless `KEBUN_TEST_DB_URL` is set. They **empty the tables**, so use a separate database:

```bash
docker compose exec postgres createdb -U kebun_user kebun_test
KEBUN_TEST_DB_URL=jdbc:postgresql://localhost:55432/kebun_test ./gradlew test
```

In PowerShell, set it first with `$env:KEBUN_TEST_DB_URL = "jdbc:postgresql://localhost:55432/kebun_test"`.

## Known limits

- The overlap check compares against every kebun. That is fine for hundreds of them, but a much bigger dataset would need a spatial index.
- Assigning a mandor to a kebun that already has one replaces the old mandor, who is then left without a kebun.
- If Hasil Panen is down, the notification is not sent again.

## More

- [API reference](docs/api.md)
- [Architecture report and risk analysis](docs/architecture-report.md), written with the group in May 2026
