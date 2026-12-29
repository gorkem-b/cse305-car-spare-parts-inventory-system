<!--
  Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
  Author: Görkem Bozkaya - 251805044
  File: README.md - Build, run, unit/integration/Selenium system testing, CI/CD, backup, and v1.0 User Manual
-->
# Car Spare Parts Inventory Control System — Release `v1.0` (PSI #3)

- **Student:** Görkem Bozkaya
- **Student ID:** `251805044`
- **Course:** CSE305 Software Engineering — Assignment #5 (Option B: Agile Process — MVP & Sprint #3 / `v1.0` Final Release)
- **Instructor:** Assoc. Prof. Dr. Fatih Soygazi
- **Delivered Scope (`80 / 80 SP` · `100%` of Product Backlog · `0` Excluded Stories):**
  - **Sprint #1 (Done — 28 SP):** `US-01`, `US-02`, `US-03`, `US-04` (`TSK-101` – `TSK-108b`, `55 hrs`)
  - **Sprint #2 (Done — 26 SP, Core MVP):** `US-05`, `US-06`, `US-07` (`TSK-201a` – `TSK-206`, `45 hrs`)
  - **Sprint #3 (Done — 26 SP + NFR/QA, Full Release `v1.0`):** `US-08`, `US-09`, `US-10`, `US-11`, `US-12`, `EN-01`, `OPS-01` (`TSK-301a` – `TSK-308`, `57 hrs`)

## Project Links (Agile Tracking, Source Control & Demo Video)
- **GitHub Repository (`v1.0` Tagged):** https://github.com/gorkem-b/cse305-car-spare-parts-inventory-system
- **Trello Sprint Board:** https://trello.com/b/a63UrxyR/cse305-car-spare-parts-inventory-control-system-%F0%9F%A7%B0
- **Demo Video (YouTube — 5:43, Full Use Cases `US-01`–`US-12` + Live Selenium E2E):** https://youtu.be/G7y6y1235mc (https://www.youtube.com/watch?v=G7y6y1235mc)

---

## 1. Domain Model Coverage (`v1.0` — 100% of Assignment #1)

| Domain Entity | Sprint | Key Attributes, Multiplicities & Business Rules |
| :--- | :---: | :--- |
| `WarehouseStaff` | S1 | `employeeNumber` (UNIQUE), `fullName`, `role` (`4` roles), BCrypt `passwordHash`, JWT auth (`HTTP 401/403`) |
| `Category` | S1 | `categoryName` (case-insensitive UNIQUE &rarr; `HTTP 409`), `description`; `1` Category *Includes* `1..*` `SparePart` |
| `Shelf` | S1 & S3 | `shelfCode` (UNIQUE &rarr; `HTTP 400`), `aisleNumber`, `capacity` (`> 0` &rarr; `HTTP 400`), live occupancy `%` (`US-12`); `1` Shelf *Stores* `1..*` `SparePart` |
| `SparePart` | S1 & S3 | `partNumber` (UNIQUE &rarr; `HTTP 409`), `name`, `brand`, `unitPrice`, `stockQuantity`, `minimumStockLevel`, capacity-guarded registration (`US-04`) & shelf relocation (`US-12`, `HTTP 422`) |
| `StockTransaction` | S2 | `transactionNumber` (UNIQUE), `date`, `transactionType` (`INBOUND` / `OUTBOUND`), `quantity` (`> 0`), append-only with `PESSIMISTIC_WRITE` row lock (`HTTP 422` on negative stock or shelf overflow), CSV audit export (`US-07`) |
| `VehicleModel` | **S3** | `make`, `modelName`, `productionYear` (`1950–2100`), normalized composite uniqueness (`HTTP 409`); M:N *Is-compatible-with* `SparePart` (`US-08`, `US-09`, `< 250 ms` indexed lookup) |
| `Supplier` | **S3** | `companyName`, `phoneNumber`, `email` (RFC-validated), `address`; M:N *Supplies* `SparePart` (`US-10`, `US-11`, embedded directly beside `US-06` Low-Stock Alert rows) |

---

## 2. Role-Based Access Control (RBAC) Matrix — All 4 Roles × 7 Modules

| Operational Role | `Staff` | `Category` | `Shelf` | `SparePart` | `StockTx` | `Vehicle` | `Supplier` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Warehouse Manager** | CRUD | CRUD | CRUD | CRUD + Relocate (`US-12`) | C, R (All), Audit CSV | R | R (+ Low-Stock Alerts) |
| **Warehouse Clerk** | R (Self) | CRUD | CRUD | C, R, U *(No Delete)* | C, R (Own only) | R | R |
| **Parts Specialist** | R (Self) | R | R | R + Fitment Links (`US-09`) | R (All) | **CRUD (`US-08`)** | R |
| **Procurement Officer** | R (Self) | R | R | R + Low-Stock Alerts (`US-06`) | R (All) | R | **CRUD + Sourcing (`US-10/11`)** |

### Default Seeded Warehouse Manager Credentials
- **Employee Number:** `EMP-001`
- **Password:** `Manager@123`
- **Role:** `WAREHOUSE_MANAGER`

---

## 3. Prerequisites, Installation & Running the Application

### Prerequisites
- **Java JDK 21+** and **Apache Maven 3.9+**
- **Node.js 20+** and **npm 10+**
- **Docker Desktop** (for PostgreSQL 15)
- **Mozilla Firefox** (used by Selenium WebDriver 4 automated system tests)

### Step 1 — Start PostgreSQL 15 via Docker Compose
```bash
docker compose up -d
```
Flyway automatically executes `V1__init_sprint1_schema.sql`, `V2__sprint2_stock_transactions.sql`, and `V3__sprint3_fitment_suppliers_and_indexes.sql` (including `EN-01` composite B-tree indexes) on backend startup.

### Step 2 — Build & Start the Spring Boot 3 Backend (`http://localhost:8080`)
```bash
mvn -f backend/pom.xml spring-boot:run
```
- **Interactive OpenAPI 3 / Swagger UI:** `http://localhost:8080/swagger-ui.html`

### Step 3 — Install & Start the Angular 19 Frontend (`http://localhost:4200`)
```bash
cd frontend
npm install
npm start
```
Open `http://localhost:4200` in your browser and sign in with `EMP-001` / `Manager@123`.

---

## 4. Automated Testing (Unit, Integration, Concurrency, JaCoCo & Selenium WebDriver E2E)

### A. Run Unit (JUnit 5 + Mockito), MockMvc Integration, Concurrency & `< 250 ms` NFR Suite + JaCoCo Gate (`>= 80%`)
```bash
mvn -B -f backend/pom.xml clean test jacoco:report
```
- Generates the HTML coverage report at `backend/target/site/jacoco/index.html` (**90.8% Line Coverage** across all 64 classes).

### B. Run Live Selenium WebDriver 4 System & NFR Test Suite (`ST-01` – `ST-25`)
With PostgreSQL 15 (`:5432`), Spring Boot (`:8080`), and Angular (`:4200`) running:
```bash
mvn -B -f backend/pom.xml test -Pselenium-e2e
```
- Launches Mozilla Firefox via Selenium WebDriver (`SeleniumSystemE2ETest.java`), executing both successful and unsuccessful browser scenarios for `US-01` through `US-12` plus measurable non-functional checks (`< 250 ms` query latency, JWT route guard security, and responsive viewport layout).
- Saves structured test execution results to `backend/target/selenium-system-results.json` and browser evidence screenshots to `backend/target/selenium-screenshots/`.

### C. Verify Angular Production Bundle & Automated PostgreSQL Backup (`EN-01`)
```bash
npm --prefix frontend run build
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/backup_postgres.ps1
```
- Continuous Integration runs automatically on GitHub Actions via `.github/workflows/ci.yml`.

---

## 5. Short User Manual (Main Operational Workflows)

1. **Staff Sign-In & Role Provisioning (`US-01`):** Sign in at `/login` as `EMP-001` (`Manager@123`). Open **Staff** to register role-scoped accounts for `Warehouse Clerk`, `Parts Specialist`, and `Procurement Officer`.
2. **Categories, Physical Shelves & Part Registration (`US-02`, `US-03`, `US-04`):** Create functional groups under **Categories**, configure aisle-mapped storage units under **Shelves**, and register parts under **Spare Parts** (automatic `HTTP 422` protection prevents exceeding shelf free capacity).
3. **Atomic Stock Movements, Low-Stock Watchlist & Audit CSV (`US-05`, `US-06`, `US-07`):** Record `INBOUND` or `OUTBOUND` movements under **Transactions & Audit** using the live projected balance preview; parts dropping `&le; minimumStockLevel` appear automatically in **Low-Stock Alerts** and clear upon replenishment. Warehouse Managers can filter the audit trail and click **Export Audit CSV**.
4. **Vehicle Fitment Matrix & Shelf Locator (`US-08`, `US-09`):** Sign in as a **Parts Specialist** and open **Vehicles & Fitment** to register normalized `VehicleModel` records (`make`, `modelName`, `productionYear`) and link compatible `SparePart` items. Any staff member can select a vehicle to locate compatible parts, live `stockQuantity`, and exact `shelfCode`.
5. **Supplier Directory & Multi-Vendor Reordering (`US-10`, `US-11`):** Sign in as a **Procurement Officer** and open **Suppliers** to manage RFC-validated vendor contacts and associate parts with one or more approved suppliers. Linked vendor phone numbers and emails appear directly beside each item in **Low-Stock Alerts**.
6. **Shelf Utilization & Capacity-Guarded Part Relocation (`US-12`):** Open **Shelves** to inspect live utilization bars (`occupied / capacity`). Warehouse Managers can click **Relocate Spare Part** to move stock between shelves safely (`HTTP 422` rollback on capacity overflow).
