# CareSync – Entity Relationship Diagram

GitHub, VS Code (with a Mermaid extension) and IntelliJ render the diagram below automatically.
You can also paste it into https://mermaid.live to export a PNG for your report.

```mermaid
erDiagram
    DOCTORS ||--o{ DOCTOR_AVAILABILITY : "has weekly schedule"
    DOCTORS ||--o{ APPOINTMENTS : "attends"
    PATIENTS ||--o{ APPOINTMENTS : "books"
    PATIENTS ||--o{ MEDICAL_RECORDS : "has history"
    DOCTORS ||--o{ MEDICAL_RECORDS : "writes"
    APPOINTMENTS ||--o| MEDICAL_RECORDS : "documented by"
    DOCTORS |o--o| USERS : "logs in as"

    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password "BCrypt hash"
        ENUM role "ADMIN | RECEPTIONIST | DOCTOR"
        BIT active
        BIGINT doctor_id FK,UK "only for DOCTOR"
        DATETIME created_at
    }
    PATIENTS {
        BIGINT id PK
        VARCHAR full_name
        DATE date_of_birth "age is calculated"
        ENUM gender
        VARCHAR phone UK
        VARCHAR email
        VARCHAR address
        VARCHAR blood_group
        DATE registration_date
    }
    DOCTORS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR specialization
        VARCHAR qualification
        VARCHAR phone UK
        VARCHAR email UK
        DECIMAL consultation_fee
        INT experience_years
        BIT active "availability status"
    }
    DOCTOR_AVAILABILITY {
        BIGINT id PK
        BIGINT doctor_id FK
        ENUM day_of_week "UK with doctor_id"
        TIME start_time
        TIME end_time
        INT slot_duration_minutes
        BIT active
    }
    APPOINTMENTS {
        BIGINT id PK
        BIGINT patient_id FK
        BIGINT doctor_id FK
        DATE appointment_date
        TIME start_time
        TIME end_time
        ENUM status "SCHEDULED | CONFIRMED | COMPLETED | CANCELLED"
        VARCHAR reason
        DATETIME created_at
        DATETIME updated_at
    }
    MEDICAL_RECORDS {
        BIGINT id PK
        BIGINT patient_id FK
        BIGINT doctor_id FK
        BIGINT appointment_id FK,UK
        DATE visit_date
        TEXT symptoms
        VARCHAR diagnosis
        TEXT prescription
        TEXT doctor_notes
        DATETIME created_at
        DATETIME updated_at
    }
```

## Relationships in words

| Relationship | Type | JPA mapping |
|---|---|---|
| Doctor → DoctorAvailability | 1 : N (max one row per weekday) | `@OneToMany(mappedBy="doctor", cascade=ALL, orphanRemoval=true)` / `@ManyToOne` |
| Patient → Appointment | 1 : N | `@OneToMany(mappedBy="patient")` / `@ManyToOne` |
| Doctor → Appointment | 1 : N | `@OneToMany(mappedBy="doctor")` / `@ManyToOne` |
| Patient → MedicalRecord | 1 : N | `@OneToMany(mappedBy="patient")` / `@ManyToOne` |
| Doctor → MedicalRecord | 1 : N | `@OneToMany(mappedBy="doctor")` / `@ManyToOne` |
| Appointment → MedicalRecord | 1 : 0..1 | `@OneToOne` with a unique `appointment_id` |
| User → Doctor | 0..1 : 0..1 (DOCTOR accounts only) | `@OneToOne` with a unique `doctor_id` |

## Text version (for slides)

```
             +-------------+        1      N +---------------------+
             |   DOCTORS   |-----------------| DOCTOR_AVAILABILITY |
             +-------------+                 +---------------------+
              |1   |1    |0..1
              |    |     +----------------- USERS (doctor login)
             N|    |N
 +----------+ |  +--------------+  1    0..1 +-----------------+
 | PATIENTS |-+--| APPOINTMENTS |------------| MEDICAL_RECORDS |
 +----------+ 1 N+--------------+            +-----------------+
      |1                                          |N
      +-------------------------------------------+
```
