# BankCore — Banking Transaction Management System

A full-stack, placement-ready **Java 21 + Spring Boot + MySQL 8** banking application demonstrating ACID transactions, pessimistic concurrency control, Spring Security (JWT + BCrypt), normalized relational database design, and a responsive Bootstrap 5 + Chart.js fintech dashboard.

---

## Features

- **Authentication & RBAC:** Customer registration, JWT login, BCrypt password hashing, and role-based access (`CUSTOMER`, `ADMIN`).
- **Customer Dashboard:** Total balance, primary account overview, 30-day income vs. expense summary, Chart.js analytics, and recent transactions.
- **Savings Accounts:** Open new savings accounts with auto-generated `BC...` account numbers and strict ownership checks.
- **Banking Operations:**
  - **Deposit & Withdrawal:** Positive `BigDecimal` validation, insufficient-balance rejection, and unique `TXN-...` reference IDs.
  - **Atomic Fund Transfers:** `@Transactional` with `PESSIMISTIC_WRITE` row locking and deterministic lock ordering to prevent deadlocks and race conditions.
- **Transaction History:** Search by reference ID, filter by transaction type (`DEPOSIT`, `WITHDRAWAL`, `TRANSFER_OUT`, `TRANSFER_IN`) and date range.
- **Beneficiary Management:** Save, view, quick-transfer to, and delete recipient accounts.
- **Admin Console:** Bank-wide metrics, customer search, account activation/deactivation, all-transaction monitor, and audit log viewer.

---

## Technology Stack

- **Backend:** Java 21, Spring Boot, Spring Web, Spring Data JPA (Hibernate), Spring Security (JWT + BCrypt), Flyway
- **Database:** MySQL 8 (plus `demo` / `test` H2 MySQL-mode profiles)
- **Frontend:** HTML5, CSS3, JavaScript, Bootstrap 5, Chart.js
- **Testing:** JUnit 5, MockMvc, concurrent multi-threaded tests

---

## Database Schema & ER Diagram

Normalized 6-table relational schema ([V1__init_schema.sql](file:///d:/JAVA%20PROJECT/src/main/resources/db/migration/V1__init_schema.sql)):

```mermaid
erDiagram
    USERS ||--o| CUSTOMERS : "has profile"
    CUSTOMERS ||--o{ ACCOUNTS : "owns"
    ACCOUNTS ||--o{ TRANSACTIONS : "records"
    CUSTOMERS ||--o{ BENEFICIARIES : "saves"
    USERS ||--o{ AUDIT_LOGS : "triggers"

    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar role
        boolean enabled
    }
    CUSTOMERS {
        bigint id PK
        bigint user_id FK
        varchar full_name
        varchar phone
        varchar address
    }
    ACCOUNTS {
        bigint id PK
        bigint customer_id FK
        varchar account_number UK
        varchar account_type
        decimal balance
        varchar status
        bigint version
    }
    TRANSACTIONS {
        bigint id PK
        varchar reference_id UK
        bigint account_id FK
        varchar counterparty_account_number
        varchar transaction_type
        decimal amount
        decimal balance_after
        varchar status
    }
    BENEFICIARIES {
        bigint id PK
        bigint customer_id FK
        varchar nickname
        varchar account_number
        varchar bank_name
    }
    AUDIT_LOGS {
        bigint id PK
        bigint user_id FK
        varchar action
        varchar entity_type
        varchar entity_id
        varchar details
    }
```

---

## REST API Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register customer + open initial savings account |
| `POST` | `/api/auth/login` | Public | Authenticate & receive JWT |
| `GET` | `/api/dashboard` | Customer | Dashboard summary, balances & 30d income/expense |
| `POST` | `/api/accounts` | Customer | Open a new savings account |
| `GET` | `/api/accounts` | Customer | List logged-in customer's accounts |
| `GET` | `/api/accounts/{id}` | Customer | View account details (owner only) |
| `POST` | `/api/transactions/deposit` | Customer | Deposit funds |
| `POST` | `/api/transactions/withdraw` | Customer | Withdraw funds |
| `POST` | `/api/transactions/transfer` | Customer | Atomic transfer between BankCore accounts |
| `GET` | `/api/transactions` | Customer | Filterable transaction history |
| `GET` | `/api/transactions/{referenceId}` | Customer | Lookup by reference ID |
| `POST` | `/api/beneficiaries` | Customer | Save transfer beneficiary |
| `GET` | `/api/beneficiaries` | Customer | List saved beneficiaries |
| `DELETE` | `/api/beneficiaries/{id}` | Customer | Remove beneficiary |
| `GET` | `/api/customer/profile` | Customer | View profile |
| `PUT` | `/api/customer/profile` | Customer | Update profile |
| `GET` | `/api/admin/dashboard` | Admin | Bank-wide KPIs |
| `GET` | `/api/admin/customers` | Admin | Search customers & accounts |
| `GET` | `/api/admin/transactions` | Admin | View all transactions |
| `PATCH` | `/api/admin/accounts/{id}/status` | Admin | Activate / deactivate an account |
| `GET` | `/api/admin/audit-logs` | Admin | View audit trail |

---

## Running BankCore

### Option A: MySQL 8 (Production / Placement Demo)
Set your MySQL credentials via environment variables (never hardcode passwords):

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
.\mvnw.cmd spring-boot:run
```

Flyway will automatically create the `bankcore` database schema (`V1__init_schema.sql`), and `DataSeeder` will seed demo accounts if empty.

### Option B: Zero-Setup Demo Profile (Embedded H2 in MySQL Mode)
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

> **Note:** If your `C:` drive is low on space, pass `-Dmaven.repo.local="D:\JAVA PROJECT\.m2\repository"` and set `$env:MAVEN_USER_HOME="D:\JAVA PROJECT\.m2"`.

Open **http://localhost:8080** in your browser.

---

## Sample Test Credentials

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@bankcore.com` | `Admin@123` |
| **Customer 1** | `alice@bankcore.com` | `Alice@123` |
| **Customer 2** | `bob@bankcore.com` | `Bob@123` |
