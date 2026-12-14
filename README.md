# StayBook - Hotel Reservation API

StayBook lets guests search available rooms, save favorites, request reservations and review confirmed stays. Hotel staff manage rooms, guests and reservations through the admin API.

This repository contains the Java 21 backend built with Spring Boot 4.1.2, Spring Security, Spring Data JPA, Liquibase and PostgreSQL 17. The React client is maintained in a separate private repository. You can run and test the API independently with the included [Postman collection](postman/StayBook_Multi_Database_API.postman_collection.json).

## Run locally

Start Docker Desktop and run the following in PowerShell from the project root.

```powershell
docker compose up -d
$env:ADMIN_PASSWORD = Read-Host 'Initial admin password' -MaskInput
$env:GUEST_PASSWORD = Read-Host 'Initial guest password' -MaskInput
.\mvnw.cmd spring-boot:run
```

The PowerShell 7 examples use masked input. In Windows PowerShell 5.1 use
`$env:ADMIN_PASSWORD = (Get-Credential -UserName admin -Message 'Admin password').GetNetworkCredential().Password`
and the same expression for the guest, or configure environment variables in the IDE.

- API base URL is `http://localhost:8089/api`. Set `FRONTEND_ORIGIN` for a frontend other than `http://localhost:5173`.
- PostgreSQL defaults to localhost port 5433 with the credentials in docker-compose.yml. Override with `DB_USERNAME`, `DB_PASSWORD`, `USER_DB_URL`, `ROOM_DB_URL`, `BOOKING_DB_URL`. The URL variables take PostgreSQL JDBC URLs.
- Compose creates three databases on the first launch of the volume. Spring runs Liquibase when the application starts. The booking database needs permission to install `btree_gist`.
- The demo admin is `admin@staybook.com`. The optional demo guest is `john.doe@example.com`. Passwords are initialized only when the corresponding environment value is provided and the account has no hash yet. Use 8 or more characters, at most 72 UTF-8 bytes. Login requires a password. The admin can set passwords on legacy accounts with the user update endpoint.
- The initial catalog has eight rooms, including penthouse 501. The API returns image URLs and the frontend bundles copies of the demo photos. Dates use the hotel timezone `Asia/Qyzylorda`.

Once Spring has started, open [the room catalog](http://localhost:8089/api/rooms) to check that the API returns JSON. If you have access to the client, run `npm ci` and `npm run dev` in its directory and open [StayBook](http://localhost:5173).

### Upgrading a lab database

The [room photo migration](src/main/resources/db/changelog/004-room-photos.sql) replaces the original demo image lists only when they still match the seed data. It fills empty description, amenity and image fields for penthouse 501 and preserves existing rates and bookings.

Liquibase preserves existing booking records and maps GUEST to USER. Review older data before migration. Invalid statuses, dates or overlapping active stays will prevent PostgreSQL from installing the new constraints. Run these read-only checks in `staybook_booking_db` and resolve any conflicts with the hotel before starting the application.

```sql
SELECT id, status FROM bookings
WHERE status NOT IN ('PENDING','CONFIRMED','CANCELLED') OR check_in_date >= check_out_date;

SELECT a.room_id, a.id, b.id FROM bookings a JOIN bookings b
  ON a.room_id = b.room_id AND a.id < b.id
 AND a.check_in_date < b.check_out_date AND a.check_out_date > b.check_in_date
WHERE a.status <> 'CANCELLED' AND b.status <> 'CANCELLED';
```

## Frontend contract

Send JSON. After login, send `Authorization: Bearer <token>` on protected requests. Tokens expire after 12 hours. The server stores SHA-256 digests of tokens and BCrypt hashes of passwords.

| Access | Method and route relative to /api | Payload or result |
|---|---|---|
| Public | POST /auth/register | firstName, lastName, email, password, optional phone. Returns a USER profile (201). |
| Public | POST /auth/login | email and password. Returns token and user. |
| Signed in | GET /auth/me, POST /auth/logout | Read profile or revoke current token (204). |
| Public | GET /rooms, GET /rooms/{id} | Inventory including isActive, description, amenities, images. |
| Public | GET /rooms/available | Requires checkInDate and checkOutDate. Optional guests (default 1), roomType, minPrice, maxPrice, amenities (comma-separated, exact names). Returns active rooms matching every filter, sorted by price. |
| USER | POST /bookings | See checkout example. Returns 201 with id, numberOfNights, totalPrice, dates, contacts, guests, status and createdAt. |
| USER | GET /bookings/my | All current and historical bookings for the signed-in guest. Use id as the reference number. |
| USER | GET /favorites | Saved room IDs, newest first. |
| USER | PUT /favorites/{roomId}, DELETE /favorites/{roomId} | Save or remove a room for the current guest. Both operations are idempotent. |
| USER | GET /reviews/my | IDs of bookings already reviewed by this guest. |
| USER | POST /bookings/{id}/review | Send `{"rating":5,"comment":"Quiet and comfortable"}`. One review per confirmed stay from the check-out date. Rating must be an integer from 1 to 5 and text must contain 1–1000 characters. |
| Public | GET /ratings, GET /rooms/{roomId}/reviews | Per-room averages and counts, or public reviews with rating, comment and date. |
| USER | PUT /bookings/{id}/cancel | Empty body. Guests can cancel their own bookings before the arrival day. |
| ADMIN | GET /admin/bookings, GET /bookings/{id} | Reservation list or one reservation. |
| ADMIN | PUT /admin/bookings/{id}/status | Send `{"status":"CONFIRMED"}` or `{"status":"CANCELLED"}`. Cancelled stays are final. |
| ADMIN | GET /admin/metrics | totalBookings includes all statuses, availableRooms counts free active rooms tonight, revenue sums confirmed reservation totals. |
| ADMIN | GET, POST /admin/rooms and GET, PUT, DELETE /admin/rooms/{id} | Create or update with roomNumber, roomType, pricePerNight, capacity. Optional description, amenities, images and isActive. Set isActive to false for maintenance. |
| ADMIN | GET, POST /users and GET, PUT, DELETE /users/{id} | firstName, lastName, email, optional phone, role and password. Email, password and role changes revoke sessions. |
| ADMIN | GET /bookings/user/{id}, GET /users/{id}/summary | User history and summary with room details. Financial totals use confirmed bookings. |

Legacy room writes at /rooms, GET /bookings and DELETE /bookings/{id} require ADMIN. The delete route cancels a booking while preserving its history. Users and rooms with booking history are protected against deletion.

### Example checkout

Search `GET /api/rooms/available?checkInDate=2030-06-10&checkOutDate=2030-06-13&guests=2&roomType=DELUXE`.
Use the id of a returned room in `POST /api/bookings`.

```json
{
  "roomId": 2,
  "checkInDate": "2030-06-10",
  "checkOutDate": "2030-06-13",
  "guests": 2,
  "contactName": "Alex Rivera",
  "contactEmail": "alex@example.org",
  "contactPhone": "+1 555 0100",
  "specialRequests": "Quiet room"
}
```

Only roomId, the dates and guests are required. Missing contact details default to the guest profile. The authenticated account owns the booking. The backend sets PENDING and multiplies the stored nightly rate by the number of nights. Show the returned total on the confirmation page.

Handle 400 for bad input, 401 for a missing or expired login, 403 for forbidden actions, 404 for missing resources and 409 for conflicts. On a booking conflict refresh search results. JSON errors include status and message, with validationErrors for invalid fields.

## Architecture

```mermaid
flowchart LR
    UI[React or Postman] --> Security[Spring Security] --> API[REST controllers]
    API --> Accounts[AuthService and UserService] --> Users[(users, access_tokens, favorites)]
    API --> Catalog[RoomService] --> Rooms[(rooms and room_categories)]
    API --> Checkout[BookingCheckout] --> Reservations[BookingService] --> Stays[(bookings, reviews)]
    Checkout --> Users
    Checkout --> Rooms
    Catalog --> Stays
```

Each database has its own DataSource, JPA repositories, transaction manager and changelog.
The catalog queries occupied room IDs in the booking database and filters candidates from the room database. The checkout service holds shared locks on the guest and room rows until the booking transaction commits. Deletion takes exclusive locks and checks history. Only the booking database receives a write during checkout.

The PostgreSQL exclusion constraint covers PENDING and CONFIRMED rows for the same room. Date ranges include arrival and exclude departure, allowing same-day turnover. Concurrent conflicting inserts yield one reservation and HTTP 409 for the other request.

## Verification and demo

- Run `.\mvnw.cmd verify` with the three databases available. The context test starts Spring and applies migrations.
- For the concurrent HTTP integration test, use test databases, set `ADMIN_PASSWORD` to the test admin password, set `$env:STAYBOOK_TEST_FLOW = 'true'` and run `.\mvnw.cmd verify`. The scenario creates two users, one room and booking history.
- Import [the Postman collection](postman/StayBook_Multi_Database_API.postman_collection.json). Set the local environment variable `adminPassword` to the demo admin password. Run the collection in order. It registers a unique guest, finds a room, verifies the price and overlap response, confirms and cancels the stay, checks logout and exercises CRUD on generated samples.

## 8. Theoretical Analysis: Transactions & Consistency in Multi-Database Systems

### 8.1. Why Local JPA Transactions Do Not Provide Atomicity Across Multiple Databases
In a single-database Spring application, `@Transactional` relies on a single `JpaTransactionManager` wrapping a single JDBC connection. It issues standard SQL commands (`BEGIN`, `COMMIT`, `ROLLBACK`) on that connection.

When an application connects to **three independent databases**:
1. **Three Separate Physical Connections:** A write that touches both `staybook_user_db` and `staybook_booking_db` involves two separate JDBC connections and two separate `PlatformTransactionManager` instances.
2. **Lack of Global Coordinator:** A standard local transaction manager only knows about its own connection. If `userTransactionManager.commit()` succeeds, but subsequently `bookingTransactionManager.commit()` fails due to a network glitch, deadlocks, or power failure, the first database cannot be automatically rolled back by the second transaction manager.
3. **Partial Failure State (Inconsistency):** This leads to the "Dual Write" problem, where one database reflects state changes while another does not, violating the **Atomicity** property of ACID transactions.

### 8.2. Solutions for Distributed Consistency
In enterprise systems, two primary patterns solve this limitation:
1. **Two-Phase Commit (2PC) / XA Transactions:**
   - Uses an XA-compliant distributed transaction coordinator (e.g., Narayana, Atomikos, Bitronix).
   - *Phase 1 (Prepare):* The coordinator asks all databases to prepare to commit and lock resources.
   - *Phase 2 (Commit):* If all acknowledge readiness, the coordinator orders a commit. If any node fails or times out, all are rolled back.
   - *Trade-offs:* High latency, blocking locks, reduced throughput, and potential single point of failure at the coordinator.
2. **Saga Pattern & Compensating Transactions (Eventual Consistency):**
   - Breaks the workflow into sequential local transactions coordinated either through events (choreography) or an orchestrator.
   - If a step fails, explicit **compensating transactions** (e.g., cancel reservation, refund payment) are executed in reverse order.
   - Preferred in modern microservices and multi-database architectures.

### 8.3. Consistency Risks When One Database is Unavailable
When retrieving cross-database aggregations (such as `GET /api/users/{id}/summary`):
- **Temporary Outage / Network Partition:** If `staybook_room_db` is unreachable while `staybook_user_db` and `staybook_booking_db` are healthy, the aggregator cannot resolve room numbers or rates.
- **Degraded Fallback vs. Fast Fail:** The service can either fail fast with a `503 Service Unavailable`, or return partial data (e.g., booking history with `room: null`) with an explanatory status flag, depending on business requirements.
- **Stale Cache / Read Inconsistencies:** If data is cached to guard against outages, changes made directly to one database can result in transient discrepancies between databases during reads.
