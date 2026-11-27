-- =====================================================================
-- CareSync - MySQL 8 schema (reference / manual setup)
--
-- You do NOT have to run this file: with JPA_DDL_AUTO=update (default)
-- Hibernate creates and updates these tables automatically from the
-- entity classes on the first start. This script documents the exact
-- structure and lets you create the database by hand if you prefer.
--
-- MySQL Workbench: File > Open SQL Script > this file > Execute (lightning icon)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS caresync_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE caresync_db;

-- ---------- doctors ----------
CREATE TABLE IF NOT EXISTS doctors (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    full_name         VARCHAR(100)  NOT NULL,
    specialization    VARCHAR(60)   NOT NULL,
    qualification     VARCHAR(120)  NOT NULL,
    phone             VARCHAR(15)   NOT NULL,
    email             VARCHAR(120)  NOT NULL,
    consultation_fee  DECIMAL(10,2) NOT NULL,
    experience_years  INT           NOT NULL,
    active            BIT(1)        NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_doctors_phone (phone),
    UNIQUE KEY uk_doctors_email (email),
    KEY idx_doctors_name (full_name),
    KEY idx_doctors_specialization (specialization)
) ENGINE=InnoDB;

-- ---------- users (login accounts) ----------
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(120) NOT NULL,
    password    VARCHAR(100) NOT NULL,              -- BCrypt hash, never plain text
    role        ENUM('ADMIN','RECEPTIONIST','DOCTOR') NOT NULL,
    active      BIT(1)       NOT NULL,              -- 0 = waiting for approval / disabled
    doctor_id   BIGINT       NULL,                  -- set only for role DOCTOR
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_doctor (doctor_id),
    KEY idx_users_role (role),
    CONSTRAINT fk_users_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB;

-- ---------- patients ----------
CREATE TABLE IF NOT EXISTS patients (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    full_name          VARCHAR(100) NOT NULL,
    date_of_birth      DATE         NOT NULL,       -- age is calculated, not stored
    gender             ENUM('MALE','FEMALE','OTHER') NOT NULL,
    phone              VARCHAR(15)  NOT NULL,
    email              VARCHAR(120) NULL,
    address            VARCHAR(255) NULL,
    blood_group        VARCHAR(3)   NULL,
    registration_date  DATE         NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_patients_phone (phone),
    KEY idx_patients_name (full_name)
) ENGINE=InnoDB;

-- ---------- doctor_availability (weekly schedule) ----------
CREATE TABLE IF NOT EXISTS doctor_availability (
    id                     BIGINT  NOT NULL AUTO_INCREMENT,
    doctor_id              BIGINT  NOT NULL,
    day_of_week            ENUM('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY') NOT NULL,
    start_time             TIME    NOT NULL,
    end_time               TIME    NOT NULL,
    slot_duration_minutes  INT     NOT NULL,
    active                 BIT(1)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_availability_doctor_day (doctor_id, day_of_week),
    CONSTRAINT fk_availability_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB;

-- ---------- appointments ----------
CREATE TABLE IF NOT EXISTS appointments (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    patient_id        BIGINT       NOT NULL,
    doctor_id         BIGINT       NOT NULL,
    appointment_date  DATE         NOT NULL,
    start_time        TIME         NOT NULL,
    end_time          TIME         NOT NULL,
    status            ENUM('SCHEDULED','CONFIRMED','COMPLETED','CANCELLED') NOT NULL,
    reason            VARCHAR(255) NULL,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_appt_doctor_date (doctor_id, appointment_date),
    KEY idx_appt_patient_date (patient_id, appointment_date),
    KEY idx_appt_status (status),
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors (id)
) ENGINE=InnoDB;

-- ---------- medical_records ----------
CREATE TABLE IF NOT EXISTS medical_records (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    patient_id      BIGINT       NOT NULL,
    doctor_id       BIGINT       NOT NULL,
    appointment_id  BIGINT       NOT NULL,
    visit_date      DATE         NOT NULL,
    symptoms        TEXT         NOT NULL,
    diagnosis       VARCHAR(500) NOT NULL,
    prescription    TEXT         NULL,
    doctor_notes    TEXT         NULL,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_records_appointment (appointment_id),      -- one record per visit
    KEY idx_records_patient_date (patient_id, visit_date),
    KEY idx_records_doctor (doctor_id),
    CONSTRAINT fk_records_patient     FOREIGN KEY (patient_id)     REFERENCES patients (id),
    CONSTRAINT fk_records_doctor      FOREIGN KEY (doctor_id)      REFERENCES doctors (id),
    CONSTRAINT fk_records_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB;
