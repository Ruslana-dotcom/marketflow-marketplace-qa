# MarketFlow QA

API tests for search, cart and checkout in a made-up marketplace.

Overselling and wrong totals hurt both buyers and sellers. Stock is tested on both sides of the boundary, and the cart total is compared to an exact value.

**Stack:** Java 17, TestNG, RestAssured, Allure, PostgreSQL, Postman

## What is tested

| Scenario | Expected result |
|---|---|
| Product search | Every result matches the query |
| Change cart quantity | Subtotal is recalculated |
| Expired promo code | 422 `PROMO_EXPIRED` |
| Order above stock | 409 `OUT_OF_STOCK` |
| Order of exactly the remaining stock | 201 |

## Run

You need JDK 17+ and Maven 3.9+.

```bash
mvn clean test
```

There is no real product behind this project. The tests start a small in-memory fake of the API (`FakeMarketApi`), so they work right after cloning. A green run shows how the tests are built, not the quality of a real system.

To run the same tests against another environment with the same API and test data:

```bash
mvn clean test -DbaseUrl=https://your-test-env
```

To open the Allure report:

```bash
mvn allure:serve
```

## Project layout

```
src/test/java/portfolio/
  api/    tests and shared request setup
  stub/   fake API
db/       schema and seed data for the local database
sql/      queries for investigating data issues
postman/  manual smoke requests
```

## Database and Postman

The SQL part is a separate sandbox: the fake API does not write to it.

```bash
docker compose up -d
docker compose exec -T postgres psql -U qa_runner -d qa_sandbox < sql/checks.sql
```

For Postman, start the fake API and import `postman/collection.json`:

```bash
java src/test/java/portfolio/stub/FakeMarketApi.java
```

## Not covered yet

- Two buyers ordering the last item at once
- Valid promo codes and how discounts stack
- Orders with items from several sellers
