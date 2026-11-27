# CareSync – Project Workflow

## 1. Request flow through the layers

```mermaid
flowchart LR
    U[Browser - React page] -->|Axios + JWT header| F[JwtAuthenticationFilter]
    F -->|valid token| C[Controller<br/>@PreAuthorize role check<br/>@Valid DTO]
    F -->|no/invalid token| E401[401 JSON error]
    C --> S[Service<br/>business rules]
    S --> R[Repository<br/>Spring Data JPA]
    R --> DB[(MySQL)]
    S -->|exception| X[GlobalExceptionHandler]
    X -->|400 / 403 / 404 / 409 JSON| U
    C -->|ApiResponse JSON| U
```

## 2. Clinic workflow

```mermaid
flowchart TD
    A[Admin adds doctor] --> B[Admin or doctor sets weekly availability]
    R[Receptionist registers patient] --> K
    B --> K[Receptionist books appointment<br/>patient + doctor + date + free slot]
    K --> V{Backend validation}
    V -->|past date / inactive doctor /<br/>non-working day / outside hours| E1[400 with explanation]
    V -->|slot taken / patient busy| E2[409 conflict message]
    V -->|ok| S1[Status: SCHEDULED]
    S1 --> S2[Reception confirms: CONFIRMED]
    S1 --> RS[Reschedule - same checks again]
    S1 --> CX[Cancel: CANCELLED - slot becomes free]
    S2 --> VIS[Patient visits doctor]
    VIS --> MR[Doctor writes medical record]
    MR --> S3[Appointment automatically COMPLETED]
    S3 --> H[Record appears in patient's medical history]
    S1 & S2 & S3 & CX --> D[Dashboard counts update from the database]
```

## 3. Appointment booking algorithm (AppointmentService.validateSlot)

```mermaid
flowchart TD
    start([Booking request]) --> p{Patient exists?}
    p -- no --> n1[404 Patient not found]
    p -- yes --> d{Doctor exists?<br/>row locked FOR UPDATE}
    d -- no --> n2[404 Doctor not found]
    d -- yes --> a{Doctor active?}
    a -- no --> b1[400 inactive]
    a -- yes --> t{Date/time in the future?}
    t -- no --> b2[400 past]
    t -- yes --> w{Availability for that weekday?}
    w -- no --> b3[400 does not work on that day]
    w -- yes --> h{start >= workStart and<br/>start + slot <= workEnd?}
    h -- no --> b4[400 outside working hours]
    h -- yes --> g{On slot boundary?}
    g -- no --> b5[400 not a valid slot start]
    g -- yes --> c1{Doctor overlap?<br/>existing.start < new.end AND<br/>existing.end > new.start,<br/>ignoring CANCELLED}
    c1 -- yes --> f1[409 doctor busy]
    c1 -- no --> c2{Patient overlap?}
    c2 -- yes --> f2[409 patient busy]
    c2 -- no --> ok([Save as SCHEDULED, 201 Created])
```

## 4. Authentication sequence

```mermaid
sequenceDiagram
    participant B as Browser
    participant A as AuthController
    participant S as AuthService
    participant DB as MySQL
    B->>A: POST /api/auth/login {email, password}
    A->>S: login()
    S->>DB: find user by email
    S->>S: BCrypt.matches(password, hash)
    S->>S: check active (approved)
    S-->>B: 200 {token (JWT, 24h), user}
    Note over B: token saved in localStorage
    B->>A: GET /api/patients  (Authorization: Bearer token)
    Note over A: JwtAuthenticationFilter verifies signature + expiry,<br/>loads user, sets ROLE_x; @PreAuthorize checks role
```
