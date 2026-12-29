# Employee Management and Payroll System (Wipro Limited)

A complete, full-stack, responsive **Employee Management and Payroll System** branded for **Wipro Limited**, built with **React.js (Vite + Bootstrap 5 + Recharts)** and **Spring Boot Microservices (Spring Cloud Gateway, Eureka Server, OpenFeign, Spring Security + JWT, JPA, OpenPDF, MySQL & H2 dev mode)**.

**Project Location:** `C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL`

---

## Local URLs

| Service | URL |
|---|---|
| **React Frontend App** | http://localhost:5173 |
| **API Gateway** | http://localhost:8080 |
| **Eureka Discovery Dashboard** | http://localhost:8761 |
| Auth Service | http://localhost:8081 |
| Employee & Performance Service | http://localhost:8082 |
| Department Service | http://localhost:8083 |
| Attendance Service | http://localhost:8084 |
| Leave Service | http://localhost:8085 |
| Payroll & Payslip Service | http://localhost:8086 |
| Notification Service | http://localhost:8087 |

---

## Quick Start (Windows PowerShell — After Restarting Your Laptop)

Portable **Eclipse Temurin JDK 17** and **Apache Maven 3.9.9** are bundled inside `.tools\`, and all 9 Spring Boot executable JARs are already built under `backend\<service>\target\`. You do **not** need to install Java, Maven, or MySQL globally to run the project in `dev` (H2 MySQL-compatibility) mode!

### Start Everything with One Command
```powershell
cd C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL
powershell -ExecutionPolicy Bypass -File .\start-all.ps1
```
Then open **http://localhost:5173** in your browser.

### Or Start Backend & Frontend Separately

**Terminal 1 — Start All 9 Backend Microservices (dev / H2):**
```powershell
cd C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL
powershell -ExecutionPolicy Bypass -File .\start-backend-dev.ps1
```

**Terminal 2 — Start React Frontend:**
```powershell
cd C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL\frontend
npm.cmd run dev
```

*(If `npm` is allowed by your PowerShell execution policy, `npm run dev` works as well; `npm.cmd run dev` always works regardless of policy.)*

### Stop All Services
```powershell
cd C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL
powershell -ExecutionPolicy Bypass -File .\stop-all.ps1
```

---

## Clean Data Mode & Initial Admin Account

This system runs in **clean, zero-fake-data mode** — no sample employees, fake managers, fake attendance, fake leaves, fake salaries, or fake notifications are loaded automatically.

- On first boot with an empty `users` table, `auth-service` bootstraps **only** the initial `ADMIN` account (customizable via environment variables `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`):
  - **Email:** `admin@company.com`
  - **Password:** `Admin@123`
  - **Role:** `ADMIN`
- **Public Registration** (`/register`) creates **EMPLOYEE** accounts only.
- **Managers** and additional roles are created securely by **Admin** via **Roles & Managers** (`/roles`).
- **Departments, Salary Structures, Payroll, Attendance, Leaves, and Reviews** start empty with clear UI empty states until real records are created.
- An optional manual SQL seed script for local demos is kept separately at `database/optional-demo-seed.sql` (never executed automatically).

---

## Rebuilding the Backend (Using Bundled JDK 17 & Maven)

```powershell
$env:JAVA_HOME = "C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL\.tools\jdk-17.0.21.1+2"
$env:PATH = "$($env:JAVA_HOME)\bin;C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL\.tools\apache-maven-3.9.9\bin;$env:PATH"
cd C:\Users\user\Documents\WIPRO_EMPLOYEE.PAYROLL\backend
mvn.cmd clean package
```

## Running with MySQL Instead of H2

1. Install and start **MySQL 8.0+**.
2. Optionally run `database\schema.sql` in MySQL Workbench (services also auto-create their 7 schemas via `createDatabaseIfNotExist=true`).
3. Set credentials if different from `root` / `root`:
   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "yourpassword"
   ```
4. Launch each built JAR **without** `--spring.profiles.active=dev`, starting `eureka-server` first, then `api-gateway`, then the 7 domain services.

---

## Features & Modules

1. **Authentication & RBAC (`auth-service`)**: Registration, login with **backend-validated role selection** (the DB/JWT role is always the source of truth; role mismatch returns `403 Forbidden`), server-side logout token revocation, BCrypt password hashing, JWT authentication, forgot/reset password flow, and strict `ADMIN` / `MANAGER` / `EMPLOYEE` access control.
2. **Department Management (`department-service`)**: Create/update/delete departments (deletion blocked if employees exist), assign managers, view department-wise employees and budgets.
3. **Employee Profiles (`employee-service`)**: Auto-generated employee codes (`EMP-1001+`), CRUD, search & filter, activate/deactivate accounts, bank/contact details, and optional login provisioning.
4. **Attendance Tracking (`attendance-service`)**: Daily check-in/out with late/half-day detection, working-hour calculation, monthly summaries, Admin/Manager manual entry, and CSV export.
5. **Leave Management (`leave-service`)**: Paid, Sick, Casual, Unpaid, Maternity, and Paternity leave applications; balance validation; Manager/Admin approve/reject queue; automatic sync to Attendance & Notifications.
6. **Salary Structures (`payroll-service`)**: Basic, HRA, transport/medical/special allowances, bonuses, incentives, PF, professional tax, income tax, and configurable unpaid leave deduction multiplier with live calculator preview.
7. **Monthly Payroll Processing (`payroll-service`)**:
   - `Gross Salary = Basic Salary + HRA + Allowances + Bonuses`
   - `Net Salary = Gross Salary - Total Deductions`
   - Automatically retrieves attendance and approved leave (paid vs. unpaid) via OpenFeign.
   - Prevents duplicate payroll processing per employee per month (`409 Conflict`).
   - Supports single-employee and batch **Process All** runs.
8. **PDF Payslip Generation (`payroll-service`)**: Branded corporate blue-and-purple **Wipro Limited** PDF payslips in **INR (₹)** powered by **OpenPDF** with attendance summary, itemized earnings/deductions, Net Pay in words (Indian numbering), preview modal, and download counter.
9. **Performance Reports (`employee-service`)**: Monthly & yearly employee evaluations, ratings, manager feedback, attendance correlation, and interactive department charts.
10. **Notifications (`notification-service`)**: Real-time unread badge, leave applied/approved/rejected alerts, payslip availability notifications, and Admin company-wide broadcasts.

---

## Project Folder Structure

```
WIPRO_EMPLOYEE.PAYROLL/
├── .tools/                    # Portable Eclipse Temurin JDK 17 & Apache Maven 3.9.9
├── backend/                   # Parent Maven aggregator + 9 Spring Boot microservices
│   ├── data/                  # Embedded H2 MySQL-mode databases (auto-created in dev mode)
│   ├── eureka-server/
│   ├── api-gateway/
│   ├── auth-service/
│   ├── department-service/
│   ├── employee-service/
│   ├── attendance-service/
│   ├── leave-service/
│   ├── payroll-service/
│   └── notification-service/
├── database/
│   ├── schema.sql             # Complete MySQL schemas with PKs, FKs, constraints & indexes
│   └── sample-data.sql        # Sample seed SQL records
├── documentation/
│   ├── ARCHITECTURE.md
│   ├── API_REFERENCE.md
│   └── TESTING_GUIDE.md
├── frontend/                  # React 18 + Vite + Bootstrap 5 + Recharts
├── logs/                      # Runtime logs for each microservice
├── postman-collection/
│   └── Employee-Management-Payroll.postman_collection.json
├── start-all.ps1              # One-command launcher (backend + frontend)
├── start-backend-dev.ps1      # Starts all 9 microservices (dev/H2 profile)
├── start-backend-dev.bat      # Double-click launcher (runs start-all.ps1)
├── stop-all.ps1               # Stops all running services cleanly
└── README.md
```

---

## Documentation
- [Architecture Overview](documentation/ARCHITECTURE.md)
- [REST API Reference](documentation/API_REFERENCE.md)
- [End-to-End Testing & Case Study Guide](documentation/TESTING_GUIDE.md)
