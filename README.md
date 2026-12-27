# DairyConnect

*Connecting Local Dairy Farmers, Consumers, and Independent Delivery Partners.*

A Spring Boot + Thymeleaf + MySQL marketplace where farmers publish daily milk, consumers book direct pickup or home delivery, and independent delivery partners arrange collection and delivery.

> **Important:** this project was written without being compiled or run in the environment that generated it (no Maven / Maven Central access there). The code and tests have been carefully reviewed but **not executed**. Run `mvn test` first; if the compiler or a test reports something, fix that one item (usually a missing import or a typo) and continue. See "If something does not compile" below.

## Tech stack
Java 21, Spring Boot 3.3, Spring MVC, Spring Data JPA, Spring Security (BCrypt, roles, sessions, CSRF), Thymeleaf, Bootstrap 5, Leaflet + OpenStreetMap, MySQL, Maven.

## Quick start

1. Install **JDK 21**, **Maven 3.9+** and **MySQL 8**.
2. (Optional) run `database/setup.sql` in MySQL. The app also creates the database itself.
3. Set your DB password (default user `root` / password `root`):
   ```
   # Windows PowerShell
   $env:DB_PASSWORD="your_mysql_password"
   # Linux / macOS
   export DB_PASSWORD=your_mysql_password
   ```
   Other variables: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`.
4. Run:
   ```
   mvn spring-boot:run
   ```
5. Open http://localhost:8080

IDE note: Lombok is used. In IntelliJ it works out of the box; in Eclipse/VS Code install the Lombok plugin/extension and enable annotation processing.

## Demo accounts (created on first start)

| Role | Email | Password |
|---|---|---|
| Admin | `admin@dairyconnect.local` | `Admin@12345` |
| Farmer | `kumar@dairyconnect.demo`, `selvi@dairyconnect.demo`, `murugan@dairyconnect.demo` | `Demo@1234` |
| Consumer | `anitha@dairyconnect.demo`, `ravi@dairyconnect.demo` | `Demo@1234` |
| Delivery partner | `arun@dairyconnect.demo`, `meena@dairyconnect.demo` | `Demo@1234` |

Admin credentials come from `ADMIN_EMAIL` / `ADMIN_PASSWORD` environment variables. **Never use the default password outside your laptop.** Set `SAMPLE_DATA=false` to skip demo farmers/consumers/partners.

## Demo script (10 minutes)

**Option A: direct pickup**
1. Log in as `anitha` → *Find farmers* → search `Chennai` → open Kumar Dairy Farm → book 3 L cow milk (morning).
2. Log in as `kumar` → *Bookings* → Accept. Anitha now sees the exact farm address + map. Kumar marks it *collected*.
3. Anitha rates the farmer.

**Option B: delivery partner workflow**
1. `ravi` → *Request home delivery* → 2 L cow milk.
2. `arun` → *Available requests* → Accept (try accepting as `meena` too: it is refused).
3. `arun` → *My deliveries* → Choose farmer → send collection request to Selvi Farms.
4. `selvi` → *Collection requests* → Confirm milk (stock is reserved).
5. `arun` → Mark collected → Out for delivery → Mark delivered. Delivery charge ₹20 = ₹19 partner + ₹1 commission.
6. `admin` → *Revenue* shows registration fees, commission and performance charges.

## Business rules implemented

* **Registration fee** (simulated payment, configurable by Admin): Farmer ₹20, Consumer ₹10, Delivery partner ₹20.
* **Delivery commission**: configurable % of the delivery charge (default 5% of ₹20 = ₹1). Only on completed DELIVERY orders, never on pickup.
* **Performance charge**: configurable % (default 3%) of a farmer's *gross* completed-order milk sales (ex: ₹2,000 → ₹60). Gross sales are not profit, and the UI says so.
* **Plans**: Basic (free), Growth ₹49, Professional ₹99, all editable by Admin. A plan flagged *replaces commission* (Professional by default) waives per-order commission/performance charges, so a user is never charged twice for the same thing. Subscription payment is simulated.
* **Stock**: separate stock per farmer × milk type × date × slot. Booking reserves litres immediately under a database row lock; reject/cancel restores them. For delivery orders, stock is reserved when the farmer confirms the collection request (re-checked under lock).
* **One partner per delivery**: the booking row is locked with `SELECT ... FOR UPDATE` (plus an optimistic `@Version`), so only one partner can accept.
* **Status flow** is enforced in one place (`BookingStatus.canMoveTo`). Pickup: PENDING → CONFIRMED (shown as "Ready for pickup") → PICKED_UP (shown as "Collected"). Delivery: DELIVERY_REQUESTED → DELIVERY_ASSIGNED → FARMER_CONFIRMATION_PENDING → FARMER_CONFIRMED → PICKED_UP → OUT_FOR_DELIVERY → DELIVERED.
* **Privacy**: exact farm address only after a confirmed booking (consumer) or confirmed collection request (partner). Customer address only after a partner accepts.
* **Security**: BCrypt, role-based URL rules, CSRF on every form, ownership checks on every order action, deactivated users are logged out immediately.

## Project structure
```
src/main/java/com/dairyconnect
  config/      SecurityConfig, DataInitializer, GlobalModelAdvice
  controller/  Home, Farmer, Consumer, Delivery, Admin, Shared
  service/     BookingService (core), StockService, ChargeService, SubscriptionService, ...
  repository/  Spring Data JPA repositories
  entity/      JPA entities and enums
  dto/         forms and report objects
  security/    UserDetails, filter, role redirect
  exception/   BusinessException, GlobalExceptionHandler
  util/        Money, Fmt (template helper)
src/main/resources/templates/{common,auth,farmer,consumer,delivery,admin}
src/main/resources/static/{css,js,images}
src/test/java  workflow, concurrency, security and calculation tests
```

## Tests
```
mvn test
```
Uses an in-memory H2 database (no MySQL needed). Covers pickup + delivery flows, stock reservation/oversell protection, cancellation, the ₹19/₹1 split, concurrent acceptance, review rules, status transitions and URL security.

## If something does not compile
Read the first error line (file + line number). Typical fixes: add a missing `import`, correct a method name. Dependencies are standard Spring Boot starters pinned by the parent POM.

## Deployment notes
Set environment variables for DB and admin credentials, use `mvn clean package` and run `java -jar target/dairyconnect-1.0.0.jar`. Put it behind HTTPS (reverse proxy) and set `server.servlet.session.cookie.secure=true`.
