# Booking API

[![CI](https://github.com/trindadeeesx/booking-api/actions/workflows/ci.yml/badge.svg)](https://github.com/trindadeeesx/booking-api/actions/workflows/ci.yml)
[![API docs](https://img.shields.io/badge/API%20docs-OpenAPI-85ea2d)](https://trindadeeesx.github.io/booking-api/)

Appointment booking for service businesses: a barbershop, a clinic, a restaurant. Customers
see the free time slots and book; staff run the day's agenda; admins manage professionals,
services and opening hours. Two people can never get the same slot.

**[API reference](https://trindadeeesx.github.io/booking-api/)**, generated from the running
application in CI.

## Problems it solves

| Problem | How it is handled | Proven by |
|---|---|---|
| Two customers book the same slot at the same moment | A PostgreSQL **exclusion constraint** (`btree_gist`) rejects two active bookings whose `tstzrange` overlaps on the same resource. No lock, no race window: the database decides, and the loser gets `409 SLOT_TAKEN`. | 20 customers racing for 10:00: exactly one booking |
| Overlap is not the same as "same start time" | Ranges are compared, so 10:15 is rejected when 10:00–10:30 is taken, while back-to-back 10:30 is allowed (`[)` bounds). | Integration and unit tests |
| A cancelled booking keeps blocking the agenda | The constraint is partial (`WHERE status IN ('PENDING','CONFIRMED')`), so cancelling frees the slot immediately. | Cancel, then rebook the same time |
| Availability that lies | Free starts are computed from several opening windows per day, the service duration, the minimum notice and existing bookings, in the business time zone. | `SlotCalculatorTest` |
| Bookings in impossible states | Explicit lifecycle `PENDING → CONFIRMED → COMPLETED / NO_SHOW`, or `CANCELLED`; completing before the start time or reopening a final booking is rejected. Optimistic locking catches two staff members editing at once. | `BookingStatusTest`, API test |
| Customers seeing or changing other people's bookings | JWT roles (CUSTOMER, STAFF, ADMIN). Someone else's booking is reported as `404`, so ids cannot be probed. Customers cancel only up to 2 hours before. | API test |

## How a booking is protected

```mermaid
flowchart LR
    A[POST /bookings] --> B{Within opening hours<br/>and minimum notice?}
    B -- no --> E1[422]
    B -- yes --> C[INSERT booking PENDING]
    C --> D{Exclusion constraint:<br/>overlaps an active booking<br/>on this resource?}
    D -- yes --> E2[409 SLOT_TAKEN]
    D -- no --> F[201 Created]
```

```sql
CONSTRAINT bookings_no_overlap EXCLUDE USING gist (
    resource_id WITH =,
    tstzrange(starts_at, ends_at, '[)') WITH &&
) WHERE (status IN ('PENDING', 'CONFIRMED'))
```

## Stack

Java 21 · Spring Boot 4 · Spring Security (OAuth2 resource server, JWT) · Spring Data JPA ·
PostgreSQL 16 · Flyway · springdoc-openapi · JUnit 5 · Testcontainers · Docker Compose ·
GitHub Actions

## Run it

```bash
docker compose up --build
```

The API starts on `http://localhost:8080` with a local admin (`admin@booking.local` /
`change-me-123`, set through `ADMIN_EMAIL` and `ADMIN_PASSWORD`).

```bash
# Log in as admin and set up a professional, a service and opening hours
TOKEN=$(curl -s localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@booking.local","password":"change-me-123"}' | jq -r .token)
curl -s localhost:8080/api/v1/resources -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"Paulo"}'
curl -s localhost:8080/api/v1/services -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"Corte","durationMinutes":30,"price":45.00}'
curl -s -X PUT localhost:8080/api/v1/resources/<resource-id>/working-hours -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"windows":[{"day":"MONDAY","opensAt":"09:00","closesAt":"12:00"},{"day":"MONDAY","opensAt":"13:00","closesAt":"19:00"}]}'

# Public: free start times for a date
curl -s "localhost:8080/api/v1/resources/<resource-id>/availability?serviceId=<service-id>&date=2030-01-07"
```

Customers sign up with `POST /api/v1/auth/register` and book with `POST /api/v1/bookings`.

## Tests

```bash
./mvnw verify
```

Integration tests run against a real PostgreSQL through Testcontainers, with a controllable
clock so "now" is deterministic. Without Docker they are skipped; CI always runs them, then
builds the image, starts the Compose stack and checks `/actuator/health`.

## Configuration

| Property | Default | Meaning |
|---|---|---|
| `booking.zone` | `America/Sao_Paulo` | Time zone of opening hours and dates |
| `booking.slot-step` | `PT15M` | Spacing between offered start times |
| `booking.minimum-notice` | `PT1H` | How far ahead customers must book |
| `booking.cancellation-notice` | `PT2H` | Until when customers may cancel on their own |
| `JWT_SECRET` | none | Base64 of at least 32 random bytes |
