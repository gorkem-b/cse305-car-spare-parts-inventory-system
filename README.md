<!--
  Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #2
  Author: Görkem Bozkaya - 251805044
  File: README.md - Setup, execution, automated verification, OpenAPI, and Sprint #1 + #2 (MVP) documentation
-->
# Car Spare Parts Inventory Control System — Sprint #2 (PSI #2 — MVP)

- **Student:** Görkem Bozkaya
- **Student ID:** `251805044`
- **Course:** CSE305 Software Engineering — Assignment #4 (Option B: Agile Process — Sprint #2 / Construction Phase)
- **Instructor:** Assoc. Prof. Dr. Fatih Soygazi
- **Delivered Scope (PSI #2 — MVP):**
  - **Sprint #1 (Done — 28 SP):** `US-01`, `US-02`, `US-03`, `US-04` (`TSK-101` – `TSK-108b`, `55 hrs`)
  - **Sprint #2 (Done — 26 SP):** `US-05`, `US-06`, `US-07` (`TSK-201a` – `TSK-206`, `45 hrs`)
  - **Cumulative MVP Total:** `54 / 80 SP` (`7 Must Have` User Stories complete)

## Project Links (Agile Tracking & Source Control)
- **GitHub Repository:** https://github.com/gorkem-b/cse305-car-spare-parts-inventory-system
- **Trello Sprint Board:** https://trello.com/b/a63UrxyR/cse305-car-spare-parts-inventory-control-system-%F0%9F%A7%B0

---

## 1. Sprint #2 Goal & Domain Scope

**Sprint #2 Goal:** Close the live operational inventory loop by delivering atomic `INBOUND`/`OUTBOUND` stock movements under pessimistic row-level locking with negative-stock prevention (`HTTP 422`), real-time low-stock threshold alerts (`stockQuantity <= minimumStockLevel`) that auto-clear on replenishment, and a filterable append-only chronological audit trail with CSV report export.

### Implemented Entities (Exact Assignment #1 Conceptual Attributes)
| Entity | Sprint | Key Attributes & Constraints |
| :--- | :---: | :--- |
| `WarehouseStaff` | S1 | `employeeNumber` (UNIQUE), `fullName`, `role`, BCrypt `passwordHash` |
| `Category` | S1 | `categoryName` (case-insensitive UNIQUE -> `HTTP 409`), `description` |
| `Shelf` | S1 | `shelfCode` (UNIQUE -> `HTTP 400`), `aisleNumber`, `capacity` (`> 0` -> `HTTP 400`) |
| `SparePart` | S1 | `partNumber` (UNIQUE -> `HTTP 409`), `name`, `brand`, `unitPrice`, `stockQuantity`, `minimumStockLevel`, `Category` FK, `Shelf` FK |
| `StockTransaction` | **S2** | `transactionNumber` (UNIQUE -> `HTTP 409`), `date`, `transactionType` (`INBOUND` / `OUTBOUND`), `quantity` (`> 0`), `SparePart` FK, `WarehouseStaff` FK (append-only; `OUTBOUND` > stock or `INBOUND` > shelf free space -> `HTTP 422`) |

> **Scope Boundary:** Sprint #3 concepts (`VehicleModel`, `Supplier`, and `Shelf` relocation analytics) remain queued for Sprint #3 (`v1.0`).

---

## 2. Role-Based Access Control (RBAC) Matrix — Sprint #1 + Sprint #2

| Operational Role | `WarehouseStaff` | `Category` | `Shelf` | `SparePart` | `StockTransaction` | `LowStockAlerts` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Warehouse Manager** | CRUD | CRUD | CRUD | CRUD | C, R (All), Audit CSV | **R** |
| **Warehouse Clerk** | R (Self) | CRUD | CRUD | C, R, U *(No Delete)* | **C, R (Own only)** | 403 Forbidden |
| **Parts Specialist** | R (Self) | R | R | R | R (All, Read-only) | 403 Forbidden |
| **Procurement Officer** | R (Self) | R | R | R | R (All, Read-only) | **R (`Alerts`)** |

### Default Seeded Warehouse Manager Credentials
- **Employee Number:** `EMP-001`
- **Password:** `Manager@123`
- **Role:** `WAREHOUSE_MANAGER`

---

## 3. Running Locally (Docker Compose + Spring Boot 3 + Angular 19)

### Step 1 — Start PostgreSQL 15
```bash
docker compose up -d
```
Flyway automatically applies `V1__init_sprint1_schema.sql` and `V2__sprint2_stock_transactions.sql` on backend startup.

### Step 2 — Run Automated Tests, Concurrency QA & JaCoCo Report (`>= 80%`)
```bash
cd backend
mvn clean test jacoco:report
```
Includes JUnit 5 unit tests, Spring `MockMvc` RBAC/BDD integration tests, and `StockTransactionConcurrencyIntegrationTest` (`CountDownLatch` multi-threaded row-locking verification). Report generated at `backend/target/site/jacoco/index.html`.

### Step 3 — Start Backend & Open Swagger UI
```bash
cd backend
mvn spring-boot:run
```
- **API Base URL:** `http://localhost:8080/api`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI Spec:** `http://localhost:8080/v3/api-docs`

### Step 4 — Build & Serve Angular Frontend
```bash
cd frontend
npm install
npm run build
npm start
```
Open `http://localhost:4200` and sign in with `EMP-001` / `Manager@123`.

---

## 4. Sprint #1 Retrospective Actions Applied in Sprint #2
1. **Mitigating `RSK-01` (Concurrent Outbound Negative Stock):** Implemented `@Lock(LockModeType.PESSIMISTIC_WRITE)` on `SparePartRepository.findByIdForUpdate(...)` and added `StockTransactionConcurrencyIntegrationTest` firing simultaneous `OUTBOUND` requests via `CountDownLatch`.
2. **Mitigating `RSK-03` (Audit Trail Integrity):** Designed `StockTransaction` as strictly append-only (no `PUT`/`DELETE` endpoints) with mandatory authenticated `WarehouseStaff` attribution, `ON DELETE RESTRICT` foreign keys, and read-only filtered CSV audit export.
