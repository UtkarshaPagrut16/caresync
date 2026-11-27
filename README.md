# CareSync – Clinic Management System

A full-stack clinic management system built with **Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA / Hibernate, MySQL 8 and React 18**.

CareSync manages patients, doctors, weekly doctor availability, conflict-free appointment booking, medical records and a live dashboard, with role-based access for administrators, receptionists and doctors.

---

## Contents

1. [Introduction](#1-introduction)
2. [Problem statement](#2-problem-statement)
3. [Objectives](#3-objectives)
4. [Features](#4-features)
5. [Technology stack](#5-technology-stack)
6. [Architecture](#6-architecture)
7. [Database design](#7-database-design)
8. [Entity relationships](#8-entity-relationships)
9. [Backend folder structure](#9-backend-folder-structure)
10. [Frontend folder structure](#10-frontend-folder-structure)
11. [API documentation](#11-api-documentation)
12. [Installation (Windows 11)](#12-installation-windows-11)
13. [Database configuration](#13-database-configuration)
14. [Run the backend](#14-run-the-backend)
15. [Run the frontend](#15-run-the-frontend)
16. [Demo login credentials](#16-demo-login-credentials)
17. [Testing](#17-testing)
18. [Future enhancements](#18-future-enhancements)
19. [Troubleshooting](#19-troubleshooting)

---

## 1. Introduction

Small and medium clinics often run on paper registers, phone calls and spreadsheets. CareSync replaces them with one web application used by the whole clinic team:

- the **receptionist** registers patients and books appointments into free time slots;
- the **doctor** sees their own schedule and patients and writes the medical record after each visit;
- the **administrator** manages doctors, schedules, user accounts and watches clinic statistics.

## 2. Problem statement

Manual clinic management causes double-booked doctors, patients booked outside working hours, lost or unreadable patient history, repeated paperwork and no clear view of the day's workload. Data is spread across registers, and anyone with access to the register can read sensitive medical notes.

## 3. Objectives

- Keep all patient, doctor, appointment and medical information in one MySQL database.
- Make appointment booking safe: never double-book a doctor or a patient, never book in the past or outside working hours.
- Give each patient an organised, chronological medical history.
- Restrict information by role (e.g. receptionists cannot read medical records).
- Show live clinic statistics calculated from real data.

## 4. Features

| Module | What it does |
|---|---|
| **Authentication & authorization** | Registration with admin approval, login/logout, BCrypt password hashing, JWT tokens (24 h), roles ADMIN / RECEPTIONIST / DOCTOR enforced on every API endpoint and every frontend route |
| **Patient management** | Register, list, search by name or phone, view details (appointments + medical history), edit, delete with safeguards (blocked when history exists), age calculated from date of birth |
| **Doctor management** | Add, list, search by name, filter by specialization and status, profile page, edit, activate/deactivate, delete with safeguards |
| **Doctor availability** | Weekly schedule per doctor (working days, start/end time, slot length), pause a day, live preview of available/booked/past slots for any date |
| **Appointment management** | Book from free slots only, view/search/filter (today, upcoming, past, date, status, doctor), confirm, complete, reschedule, cancel, delete (admin) |
| **Conflict detection** | Patient must exist · doctor must exist and be active · no past bookings · doctor must work that day · inside working hours · aligned to slot · no overlap for the doctor · no overlap for the patient · cancelled slots are free again · row lock against simultaneous bookings · clear error messages |
| **Medical records** | Doctor writes symptoms, diagnosis, prescription and notes per visit; appointment automatically becomes COMPLETED; full patient history; edit by author or admin; no automated diagnosis |
| **Dashboard** | Total patients, doctors, today's, upcoming, completed and cancelled appointments; 7-day bar chart; status donut chart; recent appointments; doctor availability today — all counted from MySQL. Doctors see their own numbers |
| **User management** | Admin creates accounts, approves registrations, changes roles, links doctor accounts to doctor profiles, deletes accounts; at least one admin is always kept |
| **Profile** | Every user can change their display name and password |
| **UX** | Responsive layout with collapsible sidebar, confirmation dialogs, loading indicators, toast notifications, empty states, inline validation messages |

## 5. Technology stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Hibernate 6, Spring Security 6, JJWT 0.12, Bean Validation, Maven |
| Database | MySQL 8 (H2 in-memory is used **only** by automated tests) |
| Frontend | React 18, JavaScript, React Router 6, Axios, HTML5, CSS3 (no UI framework), Vite 5 (dev server/build) |
| Testing | JUnit 5, Mockito, Spring Boot Test, MockMvc, Vitest + React Testing Library |
| Tools | IntelliJ IDEA, VS Code, MySQL Workbench, Postman, Git |

> Vite is used instead of Create React App because Create React App is deprecated; it only runs and builds the React code.

## 6. Architecture

```
 React (Vite, :5173)                         Spring Boot (:8080)                              MySQL (:3306)
 ┌──────────────────┐   HTTP + JSON   ┌─────────────────────────────────────────────┐   JDBC   ┌───────────┐
 │ pages/components │  Authorization: │ Security: JwtAuthenticationFilter + roles   │          │           │
 │ context (auth)   │ ───────────────▶│ Controller  (REST, @Valid, @PreAuthorize)   │          │ caresync_ │
 │ services (Axios) │   Bearer <JWT>  │ Service     (business rules, conflicts)     │ ───────▶ │    db     │
 │ utils/validators │ ◀────────────── │ Repository  (Spring Data JPA, queries)      │          │           │
 └──────────────────┘   ApiResponse   │ Entity ↔ DTO mapping · GlobalExceptionHandler│          └───────────┘
                                      └─────────────────────────────────────────────┘
```

Layers (backend):

| Layer | Package | Responsibility |
|---|---|---|
| Controller | `controller` | HTTP endpoints, request validation (`@Valid`), role checks (`@PreAuthorize`) |
| Service | `service` | Business rules: booking/conflict checks, status transitions, delete safeguards, doctor data scoping |
| Repository | `repository` | Database access with Spring Data JPA, JPQL queries and Specifications |
| Entity | `entity` | JPA entities and relationships |
| DTO | `dto` | Request/response objects; entities are never returned directly |
| Security | `security` | JWT creation/validation, user loading, 401/403 JSON responses |
| Exception | `exception` | Custom exceptions + `@RestControllerAdvice` global handler |
| Validation | `validation` | Shared regex rules and a custom `@ValidTimeRange` constraint |
| Config | `config` | Security, CORS, Jackson, Clock, demo seed, admin bootstrap |

More diagrams (request flow, clinic workflow, booking algorithm, login sequence): [`docs/WORKFLOW.md`](docs/WORKFLOW.md).

## 7. Database design

Six tables: `users`, `patients`, `doctors`, `doctor_availability`, `appointments`, `medical_records`.

- Full column list, constraints and design decisions: [`docs/DATABASE_SCHEMA.md`](docs/DATABASE_SCHEMA.md)
- SQL script: [`database/schema.sql`](database/schema.sql) (optional — Hibernate creates the tables automatically)

## 8. Entity relationships

```
Doctor 1 ── N DoctorAvailability      (one row per weekday)
Doctor 1 ── N Appointment N ── 1 Patient
Doctor 1 ── N MedicalRecord N ── 1 Patient
Appointment 1 ── 0..1 MedicalRecord   (one record per visit)
User 0..1 ── 0..1 Doctor              (DOCTOR login accounts)
```

ER diagram (Mermaid, renders on GitHub): [`docs/ER_DIAGRAM.md`](docs/ER_DIAGRAM.md)

## 9. Backend folder structure

```
backend/
├── pom.xml
├── env.properties.example          ← copy to env.properties (git-ignored) and set your passwords
└── src/
    ├── main/java/com/caresync/
    │   ├── CareSyncApplication.java
    │   ├── config/        AppProperties, SecurityConfig, JacksonConfig, ClockConfig,
    │   │                  DevDataSeeder (demo data), AdminBootstrapRunner
    │   ├── controller/    Auth, User, Patient, Doctor, Availability, Appointment,
    │   │                  MedicalRecord, Dashboard, Health controllers
    │   ├── service/       AuthService, UserService, PatientService, DoctorService,
    │   │                  AvailabilityService, AppointmentService, MedicalRecordService,
    │   │                  DashboardService, HealthService
    │   ├── repository/    6 repositories + AppointmentSpecifications (dynamic filters)
    │   ├── entity/        User, Patient, Doctor, DoctorAvailability, Appointment,
    │   │                  MedicalRecord + enums Role, Gender, AppointmentStatus
    │   ├── dto/           request/response records, ApiResponse, ErrorResponse, DtoMapper
    │   ├── security/      JwtService, JwtAuthenticationFilter, UserPrincipal,
    │   │                  CustomUserDetailsService, CurrentUserService, 401/403 handlers
    │   ├── exception/     GlobalExceptionHandler + custom exceptions
    │   └── validation/    ValidationPatterns, @ValidTimeRange
    ├── main/resources/application.yml
    └── test/
        ├── java/com/caresync/
        │   ├── service/       AppointmentServiceTest, AvailabilityServiceTest  (Mockito)
        │   ├── integration/   Auth, Patient, Doctor, Appointment, MedicalRecord+Dashboard (MockMvc + H2)
        │   └── controller/    HealthControllerTest
        └── resources/application-test.yml
```

## 10. Frontend folder structure

```
frontend/
├── package.json · vite.config.js · index.html · .env.example
└── src/
    ├── main.jsx · App.jsx (routes)
    ├── layouts/     AppLayout (sidebar + topbar), AuthLayout
    ├── pages/       Login, Register, Dashboard, Patients, PatientForm (add/edit), PatientDetails,
    │                Doctors, DoctorForm (add/edit), DoctorDetails, Appointments, BookAppointment
    │                (book/reschedule), Availability, MedicalRecords, UserManagement, Profile,
    │                SystemStatus, NotFound
    ├── components/  ProtectedRoute, Modal, ConfirmDialog, FormField, SearchInput, StatusBadge,
    │                StatCard, BarChart, DonutChart, SlotPicker, MedicalRecordModal, Spinner,
    │                EmptyState, ErrorState, PageHeader, Icon, BrandLogo
    ├── services/    apiClient (Axios + JWT interceptor) and one service per backend module
    ├── context/     AuthContext (login state), ToastContext (notifications)
    ├── hooks/       useAuth, useToast, useDebounce
    ├── utils/       constants, formatters, validators, errorUtils
    ├── assets/styles/global.css   (design system)
    └── __tests__/   Vitest + React Testing Library tests
```

## 11. API documentation

Full reference with every endpoint, role and example body: [`docs/API.md`](docs/API.md).
Postman collection: [`postman/CareSync.postman_collection.json`](postman/CareSync.postman_collection.json) (Postman → Import → file; run **Login as Admin** first, the token is stored automatically).

| Module | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me` |
| Users | `GET/POST /api/users`, `GET/PUT/DELETE /api/users/{id}`, `PUT /api/users/me`, `PUT /api/users/me/password` |
| Patients | `POST/GET /api/patients`, `GET/PUT/DELETE /api/patients/{id}` |
| Doctors | `POST/GET /api/doctors`, `GET /api/doctors/specializations`, `GET/PUT/DELETE /api/doctors/{id}`, `PATCH /api/doctors/{id}/status` |
| Availability | `POST /api/availability`, `GET /api/availability/doctor/{doctorId}`, `GET /api/availability/doctor/{doctorId}/slots?date=`, `PUT/DELETE /api/availability/{id}` |
| Appointments | `POST/GET /api/appointments`, `GET/PUT/DELETE /api/appointments/{id}`, `PATCH /api/appointments/{id}/status` |
| Medical records | `POST/GET /api/medical-records`, `GET /api/medical-records/patient/{patientId}`, `GET/PUT /api/medical-records/{id}` |
| Dashboard | `GET /api/dashboard/stats`, `GET /api/dashboard/appointments` |
| Health | `GET /api/health` |

## 12. Installation (Windows 11)

Install these once:

| Software | Version | Download | Check in PowerShell |
|---|---|---|---|
| JDK | 17 (e.g. Eclipse Temurin 17) | https://adoptium.net | `java -version` |
| Maven | 3.9+ (or use IntelliJ's bundled Maven) | https://maven.apache.org/download.cgi | `mvn -v` |
| MySQL Server + Workbench | 8.x | https://dev.mysql.com/downloads/installer/ | `mysql --version` |
| Node.js | 20 LTS or newer | https://nodejs.org | `node -v` and `npm -v` |

Maven on Windows: unzip it to e.g. `C:\tools\apache-maven-3.9.9`, then add `C:\tools\apache-maven-3.9.9\bin` to **Path** (Start → "Edit the system environment variables" → Environment Variables). Also make sure `JAVA_HOME` points to the JDK 17 folder. Open a **new** PowerShell window afterwards.

Extract the ZIP, for example to `C:\Projects\caresync`.

## 13. Database configuration

1. Make sure the MySQL service is running (Windows Services → **MySQL80** → Running).
2. Create the configuration file:

   ```powershell
   cd C:\Projects\caresync\backend
   Copy-Item env.properties.example env.properties
   notepad env.properties
   ```

3. In `env.properties` set at least:

   ```properties
   DB_USERNAME=root
   DB_PASSWORD=<your MySQL root password>
   JWT_SECRET=<any random text of 32+ characters>
   SEED_DEMO_DATA=true
   DEMO_PASSWORD=Demo@1234
   ```

   Generate a random JWT secret in PowerShell:

   ```powershell
   -join ((48..57) + (65..90) + (97..122) | Get-Random -Count 48 | ForEach-Object {[char]$_})
   ```

4. The database `caresync_db` and all tables are created automatically on the first start (`createDatabaseIfNotExist=true` + Hibernate `ddl-auto=update`). Optionally create it yourself by running [`database/schema.sql`](database/schema.sql) in MySQL Workbench.

`env.properties` is listed in `.gitignore`, so your passwords are never uploaded to GitHub.

## 14. Run the backend

```powershell
cd C:\Projects\caresync\backend
mvn spring-boot:run
```

The first run downloads dependencies (needs internet, a few minutes). The backend is ready when the log shows `Started CareSyncApplication`; with `SEED_DEMO_DATA=true` it also logs `Demo data loaded`.

Check it in a second PowerShell window:

```powershell
Invoke-RestMethod http://localhost:8080/api/health
```

**IntelliJ IDEA:** File → Open → select the `backend` folder → wait for Maven import → run `CareSyncApplication`. IntelliJ uses the `backend` folder as working directory, so `env.properties` is found automatically.

Build a runnable JAR instead:

```powershell
mvn clean package
java -jar target\caresync-backend-1.0.0.jar
```

(Run the `java -jar` command from the `backend` folder so `env.properties` is picked up.)

## 15. Run the frontend

In a **second** PowerShell window:

```powershell
cd C:\Projects\caresync\frontend
Copy-Item .env.example .env
npm install
npm run dev
```

Open **http://localhost:5173** and log in. (`npm install` is needed only the first time.)

Production build: `npm run build` (output in `frontend\dist`).

## 16. Demo login credentials

Created by the development seed on the first start when `SEED_DEMO_DATA=true` and the database is empty. All demo accounts use the password from `DEMO_PASSWORD` (default in the example file: **`Demo@1234`**).

| Role | Email | What to show |
|---|---|---|
| Administrator | `admin@caresync.local` | Everything: users, doctors, schedules, dashboard |
| Receptionist | `reception@caresync.local` | Patients and appointments; no medical records / users |
| Doctor | `arjun.mehta@caresync.local` | Own appointments and patients, medical records, own schedule |
| Doctor | `priya.sharma@caresync.local` | Second doctor, to show data separation |
| Pending receptionist | `sunil.rao@caresync.local` | Cannot log in until the admin clicks **Approve** in User Management |

Demo data: 3 doctors (General Medicine – every day, Cardiology – Mon–Sat, Pediatrics – Mon/Wed/Fri), 5 patients, 12 appointments (completed, confirmed, scheduled, cancelled; past, today and upcoming), 3 medical records.

**Reset the demo:** run [`database/reset_database.sql`](database/reset_database.sql) in MySQL Workbench and restart the backend.

**Without demo data:** set `SEED_DEMO_DATA=false` and fill `ADMIN_EMAIL` / `ADMIN_PASSWORD` in `env.properties`; the first administrator is created at startup.

> These are development-only credentials. Never use them on a real server; change `DEMO_PASSWORD`, `JWT_SECRET` and the database password, and set `SEED_DEMO_DATA=false`.

### Suggested 5-minute jury demo

1. Log in as **admin** → dashboard (live numbers and charts).
2. **Doctors** → open Dr. Priya Sharma → schedule; **Doctor Availability** → add Sunday.
3. Log out → log in as **reception** → **Patients → Add patient** (show validation messages) → **Book appointment** → pick a free slot.
4. Try to book the **same slot** for another patient → conflict message (409). Cancel the first appointment → the slot becomes free again.
5. Log in as **arjun.mehta** → **Appointments → Add record** on today's visit → appointment becomes Completed → open the patient's medical history.
6. Show that the receptionist cannot open **Medical Records** (page and API both return "no access").

## 17. Testing

### Backend (JUnit 5, Mockito, Spring Boot Test, MockMvc)

```powershell
cd C:\Projects\caresync\backend
mvn test
```

Tests use an in-memory H2 database, so MySQL does not need to be running.

| Test class | Covers |
|---|---|
| `AppointmentServiceTest` (Mockito) | Valid booking + end time, past date, past time today, inactive doctor, non-working day, outside hours, misaligned slot, doctor overlap, patient double booking, unknown patient, status transitions, reschedule ignores itself |
| `AvailabilityServiceTest` (Mockito) | Slot generation (past/booked/available), reschedule view, non-working day, inactive doctor, duplicate day, doctor editing another doctor's schedule |
| `AuthIntegrationTest` | Login + token use, wrong password 401, registration pending approval → admin approves → login, ADMIN self-registration blocked, validation, invalid token, deactivated user, admin-only users API, password change |
| `PatientIntegrationTest` | CRUD and search, field validation, duplicate phone 409, delete permissions and history protection, doctor sees only own patients |
| `DoctorIntegrationTest` | CRUD, search/filters, activate/deactivate, receptionist forbidden, duplicate email, delete blocked by history, validation |
| `AppointmentIntegrationTest` | Real conflict queries: booking, doctor overlap, patient overlap, cancelled slot reuse, past date, outside hours, invalid slot, non-working day, inactive doctor, reschedule, slots endpoint, filters, doctor scoping, role restrictions |
| `MedicalRecordAndDashboardIntegrationTest` | Record creation completes appointment, duplicate record 409, history, edit by author only, receptionist blocked, validation rules, dashboard counts and doctor scope |
| `HealthControllerTest`, `CareSyncApplicationTests` | Context starts, public health endpoint, JSON 401, CORS |

### Frontend (Vitest + React Testing Library)

```powershell
cd C:\Projects\caresync\frontend
npm test
```

Covers formatters, validators, error handling, route protection by role, the login page (validation, success, server error) and the slot picker.

### Manual API testing

Import `postman/CareSync.postman_collection.json` into Postman, run **Login as Admin**, then any request. The collection includes intentional failure cases (409 conflict, 400 validation, 401 wrong password).

## 18. Future enhancements

- Email/SMS appointment reminders
- Billing and invoices using the consultation fee
- Patient self-service portal for online booking
- Printable prescriptions (PDF)
- Doctor leave/holiday calendar on top of the weekly schedule
- Refresh tokens and password reset by email
- Audit log of who viewed or changed medical records
- Pagination for very large patient lists
- Docker Compose for one-command start-up; Flyway database migrations

## 19. Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user 'root'@'localhost'` | Wrong `DB_PASSWORD` in `backend\env.properties` |
| `Communications link failure` | MySQL service not running, or not on port 3306 |
| `JWT_SECRET is missing or shorter than 32 characters` | Set a 32+ character `JWT_SECRET` in `env.properties` |
| Backend starts but no demo users | Demo seed runs only when the `users` table is empty — run `database/reset_database.sql`, restart |
| `Port 8080 was already in use` | Close the other program, or set `SERVER_PORT=8081` in `env.properties` **and** `VITE_API_BASE_URL=http://localhost:8081/api` in `frontend\.env` |
| Browser shows "Cannot reach the CareSync server" | Backend is not running, or `frontend\.env` points to the wrong URL |
| CORS error in the browser console | `CORS_ALLOWED_ORIGINS` in `env.properties` must match the frontend URL (default `http://localhost:5173`) |
| `'mvn' is not recognized` | Add Maven's `bin` folder to Path and reopen PowerShell, or run from IntelliJ |
| `npm.ps1 cannot be loaded because running scripts is disabled` | Run once: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` |
