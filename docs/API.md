# CareSync – REST API Reference

Base URL: `http://localhost:8080/api`

Every endpoint except **health**, **login** and **register** needs this header:

```
Authorization: Bearer <token from /api/auth/login>
```

## Response format

Success:

```json
{ "success": true, "message": "Appointment booked successfully", "data": { ... }, "timestamp": "2026-11-22T16:30:00" }
```

Error:

```json
{
  "success": false, "status": 409, "error": "Conflict",
  "message": "Dr. Arjun Mehta already has an appointment from 10:00 to 10:30 on 24 Nov 2026. Please choose another slot.",
  "path": "/api/appointments", "timestamp": "2026-11-22T16:30:00"
}
```

Validation error (400) also carries `fieldErrors`, e.g. `{ "phone": "must be a valid 10-digit mobile number starting with 6-9" }`.

| Status | Meaning in CareSync |
|---|---|
| 200 / 201 | OK / created |
| 400 | Invalid input or broken clinic rule (past date, outside working hours, inactive doctor, ...) |
| 401 | Not logged in, wrong password, expired or invalid token |
| 403 | Logged in but your role is not allowed, or account pending approval |
| 404 | Record does not exist |
| 409 | Conflict with existing data (slot already booked, duplicate phone/email, record has history) |
| 500 | Unexpected server error (details are logged on the server only) |

Formats: dates `yyyy-MM-dd`, times `HH:mm`, statuses and roles in UPPER CASE.

---

## Health

| Method | URL | Access | Description |
|---|---|---|---|
| GET | `/health` | public | API and database status (503 if MySQL is unreachable) |

## Authentication

| Method | URL | Access | Body / notes |
|---|---|---|---|
| POST | `/auth/login` | public | `{ "email", "password" }` → `{ token, tokenType, expiresAt, user }` |
| POST | `/auth/register` | public | `{ "fullName", "email", "password", "role": "RECEPTIONIST" \| "DOCTOR" }` → account created **inactive** (admin approval needed) |
| GET | `/auth/me` | any role | Current user |

Logout: the frontend deletes the token (JWT is stateless). Tokens expire after `JWT_EXPIRATION_MS` (default 24 h).

## Users

| Method | URL | Access | Body / notes |
|---|---|---|---|
| GET | `/users` | ADMIN | All accounts |
| GET | `/users/{id}` | ADMIN | |
| POST | `/users` | ADMIN | `{ fullName, email, password, role, doctorId }` (doctorId required for DOCTOR) |
| PUT | `/users/{id}` | ADMIN | `{ fullName, role, doctorId, active }` – approve, disable, change role, link doctor |
| DELETE | `/users/{id}` | ADMIN | Cannot delete yourself or the last admin |
| PUT | `/users/me` | any role | `{ fullName }` |
| PUT | `/users/me/password` | any role | `{ currentPassword, newPassword }` |

## Patients

| Method | URL | Access | Body / notes |
|---|---|---|---|
| POST | `/patients` | ADMIN, RECEPTIONIST | `{ fullName, dateOfBirth, gender, phone, email?, address?, bloodGroup? }` |
| GET | `/patients?search=` | ADMIN, RECEPTIONIST, DOCTOR | Search by name or phone. Doctors get only their own patients |
| GET | `/patients/{id}` | ADMIN, RECEPTIONIST, DOCTOR (own patients) | Includes calculated `age` |
| PUT | `/patients/{id}` | ADMIN, RECEPTIONIST | Same body as POST |
| DELETE | `/patients/{id}` | ADMIN | 409 if the patient has appointments or medical records |

Example body:

```json
{ "fullName": "Kavya Nair", "dateOfBirth": "1993-07-19", "gender": "FEMALE",
  "phone": "9000011111", "email": "kavya@example.com", "address": "Pune", "bloodGroup": "A+" }
```

## Doctors

| Method | URL | Access | Body / notes |
|---|---|---|---|
| POST | `/doctors` | ADMIN | `{ fullName, specialization, qualification, phone, email, consultationFee, experienceYears, active? }` |
| GET | `/doctors?search=&specialization=&active=` | any role | All filters optional |
| GET | `/doctors/specializations` | any role | Distinct specializations |
| GET | `/doctors/{id}` | any role | Includes `workingDays`, `hasUserAccount` |
| PUT | `/doctors/{id}` | ADMIN | Same body as POST |
| PATCH | `/doctors/{id}/status` | ADMIN | `{ "active": false }` – deactivate / activate |
| DELETE | `/doctors/{id}` | ADMIN | 409 if the doctor has history or a login account (deactivate instead) |

## Doctor availability

| Method | URL | Access | Body / notes |
|---|---|---|---|
| POST | `/availability` | ADMIN, DOCTOR (own) | `{ doctorId, dayOfWeek, startTime, endTime, slotDurationMinutes, active? }` |
| GET | `/availability/doctor/{doctorId}` | any role | Weekly schedule |
| GET | `/availability/doctor/{doctorId}/slots?date=2026-11-24&excludeAppointmentId=` | any role | Every slot marked `AVAILABLE`, `BOOKED` or `PAST` |
| PUT | `/availability/{id}` | ADMIN, DOCTOR (own) | Same body as POST |
| DELETE | `/availability/{id}` | ADMIN, DOCTOR (own) | |

Example body: `{ "doctorId": 1, "dayOfWeek": "MONDAY", "startTime": "09:00", "endTime": "13:00", "slotDurationMinutes": 30 }`

## Appointments

| Method | URL | Access | Body / notes |
|---|---|---|---|
| POST | `/appointments` | ADMIN, RECEPTIONIST | `{ patientId, doctorId, appointmentDate, startTime, reason? }` – end time is calculated |
| GET | `/appointments?search=&date=&from=&to=&status=&doctorId=&patientId=&recordPending=` | any role | Doctors receive only their own |
| GET | `/appointments/{id}` | any role (doctor: own) | |
| PUT | `/appointments/{id}` | ADMIN, RECEPTIONIST | Reschedule – same body as POST (patient cannot change), status returns to SCHEDULED |
| PATCH | `/appointments/{id}/status` | ADMIN, RECEPTIONIST, DOCTOR (confirm/complete own) | `{ "status": "CONFIRMED" \| "COMPLETED" \| "CANCELLED" }` |
| DELETE | `/appointments/{id}` | ADMIN | 409 if a medical record exists |

Booking rules (all enforced in `AppointmentService`): patient exists · doctor exists and is active · not in the past · doctor works that weekday · inside working hours · on a slot boundary · no overlap for the doctor · no overlap for the patient · cancelled appointments do not occupy slots.

Status transitions: `SCHEDULED → CONFIRMED | COMPLETED | CANCELLED`, `CONFIRMED → COMPLETED | CANCELLED`. `COMPLETED` and `CANCELLED` are final; future appointments cannot be completed.

## Medical records (ADMIN and DOCTOR only)

| Method | URL | Access | Body / notes |
|---|---|---|---|
| POST | `/medical-records` | ADMIN, DOCTOR (own appointment) | `{ appointmentId, symptoms, diagnosis, prescription?, doctorNotes? }` – marks the appointment COMPLETED |
| GET | `/medical-records?search=` | ADMIN (all), DOCTOR (written by them) | |
| GET | `/medical-records/patient/{patientId}` | ADMIN, DOCTOR (patients they treat) | Full history, newest first |
| GET | `/medical-records/{id}` | ADMIN, DOCTOR (patients they treat) | |
| PUT | `/medical-records/{id}` | ADMIN, DOCTOR (author) | `{ symptoms, diagnosis, prescription?, doctorNotes? }` |

## Dashboard

| Method | URL | Access | Notes |
|---|---|---|---|
| GET | `/dashboard/stats` | any role | Counts from MySQL. Admin/receptionist: clinic-wide; doctor: own data |
| GET | `/dashboard/appointments` | any role | 8 most recently booked appointments |
