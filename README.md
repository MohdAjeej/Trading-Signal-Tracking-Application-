# Trading Signal Tracker

A Spring Boot backend for creating and tracking cryptocurrency trading signals with live Binance price integration.

---

## Tech Stack

- Java 17 | Spring Boot 3.2 | Spring MVC | Spring Data JPA
- PostgreSQL | Maven | JUnit 5 | Mockito
- Swagger / OpenAPI (springdoc-openapi)
- Spring Scheduler (`@Scheduled`) for background evaluation

---

## Setup Instructions

### Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 14+

### Database Setup

```sql
CREATE DATABASE trading_signals;
CREATE USER postgres WITH PASSWORD 'postgres';
GRANT ALL PRIVILEGES ON DATABASE trading_signals TO postgres;
```

Or update `application.properties` with your own credentials:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/trading_signals
spring.datasource.username=YOUR_USER
spring.datasource.password=YOUR_PASSWORD
```

The schema is created automatically via `spring.jpa.hibernate.ddl-auto=update`.

### Run the Application

```bash
cd trading-signal-tracker
mvn spring-boot:run
```

### Run Tests

```bash
mvn test
```

---

## API Documentation

Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

OpenAPI JSON: [http://localhost:8080/api-docs](http://localhost:8080/api-docs)

---

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/signals` | Create a new trading signal |
| GET | `/api/signals` | Get all signals |
| GET | `/api/signals/{id}` | Get signal by ID |
| GET | `/api/signals/{id}/status` | Get live status (fetches Binance price) |
| DELETE | `/api/signals/{id}` | Delete a signal |

### Create Signal — Example Request

```json
POST /api/signals
{
  "symbol": "BTCUSDT",
  "direction": "BUY",
  "entryPrice": 65000,
  "stopLoss": 63000,
  "targetPrice": 70000,
  "entryTime": "2026-06-27T10:00:00",
  "expiryTime": "2026-06-28T10:00:00"
}
```

---

## Architecture Overview

### Project Structure

```
src/main/java/com/trading/signal/
├── controller/       # REST endpoints (SignalController)
├── service/          # Business logic (SignalService, BinanceService, SignalEvaluationService)
├── repository/       # Spring Data JPA (SignalRepository)
├── entity/           # JPA entity (Signal)
├── dto/              # Request/Response DTOs
├── enums/            # Direction, SignalStatus
├── validation/       # @ValidSignal annotation + SignalValidator
├── exception/        # GlobalExceptionHandler, custom exceptions
└── config/           # RestClient, OpenAPI config
```

### Business Logic Flow

1. **Signal Creation** — `POST /api/signals` validates using Jakarta Bean Validation (`@ValidSignal`), then persists the signal with `OPEN` status.
2. **Live Status Check** — `GET /api/signals/{id}/status` fetches the current price from Binance, evaluates status via `SignalEvaluationService`, and persists any state changes.
3. **Background Evaluation** — `@Scheduled` cron (every 30 seconds) runs `evaluateOpenSignals()` which fetches prices for all `OPEN` signals and transitions them to `TARGET_HIT`, `STOPLOSS_HIT`, or `EXPIRED` as needed.
4. **Final States** — `TARGET_HIT`, `STOPLOSS_HIT`, and `EXPIRED` are terminal; the evaluator short-circuits immediately for these.

### Validation Rules

| Direction | Stop Loss | Target Price |
|-----------|-----------|--------------|
| BUY | < Entry Price | > Entry Price |
| SELL | > Entry Price | < Entry Price |

- Entry time may be up to 24 hours in the past
- Expiry time must be after entry time

### Binance Integration

`BinanceService` calls `GET https://api.binance.com/api/v3/ticker/price?symbol={symbol}` using Spring's `RestClient`. No API key is required. Errors are caught and wrapped as `BinanceApiException` (HTTP 503).

### Status Transition Rules

```
BUY:  price >= targetPrice  → TARGET_HIT
      price <= stopLoss     → STOPLOSS_HIT
SELL: price <= targetPrice  → TARGET_HIT
      price >= stopLoss     → STOPLOSS_HIT

If current time > expiryTime and still OPEN → EXPIRED
Final states (TARGET_HIT, STOPLOSS_HIT, EXPIRED) never transition again.
```

### ROI Calculation

```
BUY ROI  = (currentPrice - entryPrice) / entryPrice * 100
SELL ROI = (entryPrice - currentPrice) / entryPrice * 100
```

Rounded to 2 decimal places. Stored in `realized_roi` when signal reaches `TARGET_HIT` or `STOPLOSS_HIT`.
