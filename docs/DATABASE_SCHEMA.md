# CareSync – Database Schema

Database: **MySQL 8**, schema `caresync_db`, engine InnoDB, charset utf8mb4.
Tables are created automatically by Hibernate from the entity classes (`JPA_DDL_AUTO=update`).
The equivalent SQL is in [`database/schema.sql`](../database/schema.sql).

## Tables

### `users` – login accounts (entity `User`)
| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | BIGINT | PK, auto increment | |
| full_name | VARCHAR(100) | NOT NULL | |
| email | VARCHAR(120) | NOT NULL, UNIQUE | login name |
| password | VARCHAR(100) | NOT NULL | BCrypt hash (60 chars) — never plain text |
| role | ENUM | NOT NULL, indexed | ADMIN, RECEPTIONIST, DOCTOR |
| active | BIT | NOT NULL | false = pending approval or disabled |
| doctor_id | BIGINT | FK → doctors.id, UNIQUE, NULL | links a DOCTOR account to its profile |
| created_at | DATETIME | NOT NULL | set automatically |

### `patients` (entity `Patient`)
| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | BIGINT | PK | |
| full_name | VARCHAR(100) | NOT NULL, indexed | searched by name |
| date_of_birth | DATE | NOT NULL | **age is calculated** from this, never stored |
| gender | ENUM | NOT NULL | MALE, FEMALE, OTHER |
| phone | VARCHAR(15) | NOT NULL, UNIQUE | 10-digit mobile, identifies the patient |
| email | VARCHAR(120) | NULL | |
| address | VARCHAR(255) | NULL | |
| blood_group | VARCHAR(3) | NULL | A+, A-, B+, B-, AB+, AB-, O+, O- |
| registration_date | DATE | NOT NULL | set by the server |

### `doctors` (entity `Doctor`)
| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | BIGINT | PK | |
| full_name | VARCHAR(100) | NOT NULL, indexed | |
| specialization | VARCHAR(60) | NOT NULL, indexed | filter |
| qualification | VARCHAR(120) | NOT NULL | |
| phone | VARCHAR(15) | NOT NULL, UNIQUE | |
| email | VARCHAR(120) | NOT NULL, UNIQUE | |
| consultation_fee | DECIMAL(10,2) | NOT NULL | money is never stored as floating point |
| experience_years | INT | NOT NULL | 0–60 |
| active | BIT | NOT NULL | availability status; inactive doctors keep history but get no new bookings |

### `doctor_availability` (entity `DoctorAvailability`)
| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | BIGINT | PK | |
| doctor_id | BIGINT | FK → doctors.id, NOT NULL | |
| day_of_week | ENUM | NOT NULL, UNIQUE with doctor_id | one rule per weekday per doctor |
| start_time / end_time | TIME | NOT NULL | end > start |
| slot_duration_minutes | INT | NOT NULL | 5–240; defines appointment length |
| active | BIT | NOT NULL | pause a day without deleting it |

### `appointments` (entity `Appointment`)
| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | BIGINT | PK | |
| patient_id | BIGINT | FK → patients.id, NOT NULL | index (patient_id, appointment_date) |
| doctor_id | BIGINT | FK → doctors.id, NOT NULL | index (doctor_id, appointment_date) — used by the conflict check |
| appointment_date | DATE | NOT NULL | |
| start_time / end_time | TIME | NOT NULL | end = start + slot duration |
| status | ENUM | NOT NULL, indexed | SCHEDULED, CONFIRMED, COMPLETED, CANCELLED |
| reason | VARCHAR(255) | NULL | |
| created_at / updated_at | DATETIME | NOT NULL | automatic |

### `medical_records` (entity `MedicalRecord`)
| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | BIGINT | PK | |
| patient_id | BIGINT | FK → patients.id | index (patient_id, visit_date) for history |
| doctor_id | BIGINT | FK → doctors.id | treating doctor |
| appointment_id | BIGINT | FK → appointments.id, UNIQUE | one record per visit |
| visit_date | DATE | NOT NULL | copied from the appointment |
| symptoms | TEXT | NOT NULL | |
| diagnosis | VARCHAR(500) | NOT NULL | typed by the doctor (no automated diagnosis) |
| prescription | TEXT | NULL | |
| doctor_notes | TEXT | NULL | |
| created_at / updated_at | DATETIME | NOT NULL | |

## Design decisions (useful for the viva)

1. **No stored age** – age changes every year; storing it would become wrong. It is computed from `date_of_birth`.
2. **Unique constraints back the service checks** – the service gives a friendly message first; the database constraint is the final safety net.
3. **Indexes match queries** – the conflict query filters by doctor + date, so `(doctor_id, appointment_date)` is indexed.
4. **Soft deactivation instead of delete** – doctors with history are deactivated, and patients/appointments with medical history cannot be deleted, so medical history is never lost.
5. **Cancelled appointments are kept** – they remain for reporting but are excluded from the overlap check, so the slot becomes free.
6. **patient_id / doctor_id on medical_records** – copied from the appointment at creation so a patient's full history is one indexed query.
7. **Pessimistic lock on booking** – the doctor row is locked (`SELECT … FOR UPDATE`) during booking so two simultaneous bookings for the same slot cannot both succeed.
