# 02 - Functional & Non-Functional Requirements
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. Functional Requirements (FR)

#### FR-01: Multi-Property Management
- The system must model and support multiple hospitality properties across diverse geographic locations.
- Each property maintains attributes including name, unique uppercase code (e.g., `SL-OCEAN`), physical address, city, state, country, contact email, and contact phone.
- Administrators can onboard new properties dynamically without service downtime.

#### FR-02: Room & Room Type Inventory
- Properties must support multiple room types, each specifying name, code, description, base price per night, and capacity limits (adults and children).
- Physical rooms must be mapped to a property and room type, tracking room number, floor level, and operational status (`ACTIVE`, `MAINTENANCE`, `INACTIVE`).
- Staff and Administrators can toggle operational room status to immediately quarantine rooms from public searches during maintenance or deep cleaning.

#### FR-03: Real-Time Dynamic Room Availability
- Guests must be able to search for available rooms across any property by supplying a valid check-in date and check-out date.
- Availability must be calculated dynamically across all physical rooms of the property, excluding:
  1. Rooms marked with status `MAINTENANCE` or `INACTIVE`.
  2. Rooms with active reservations (`CONFIRMED` or `PENDING`) overlapping the requested date range.

#### FR-04: Double-Booking Prevention & Reservation Creation
- Guests can reserve an available room, generating an immutable, unique alphanumeric booking reference (format: `SL-YYYY-XXXXXXXX`).
- Date intervals must adhere to the **half-open interval standard**:
  - Check-in date is **inclusive** (guest occupies room from check-in afternoon).
  - Check-out date is **exclusive** (guest vacates room by check-out morning).
- An active reservation $R_1 = [S_1, E_1)$ conflicts with requested booking $R_2 = [S_2, E_2)$ if and only if:
  $$S_1 < E_2 \quad \text{AND} \quad E_1 > S_2$$
- Any overlapping booking attempt must be atomically rejected with **HTTP 409 Conflict**.
- Boundary bookings where $S_2 = E_1$ (new check-in equals previous check-out) must be explicitly permitted.

#### FR-05: Non-Destructive Cancellation Workflow
- Authenticated guests can cancel their own active bookings, and staff/admins can cancel bookings system-wide.
- Cancellation must be executed as a non-destructive state transition (`CONFIRMED` $\to$ `CANCELLED`).
- The system records the cancellation timestamp and optional cancellation reason.
- Once cancelled, the room's inventory is immediately returned to the pool of available rooms.

#### FR-06: Identity & Role-Based Access Control (RBAC)
- Three hierarchical roles are enforced:
  - **GUEST**: Can register, log in, browse properties, inspect room availability, create bookings, view personal bookings, and cancel personal bookings.
  - **STAFF**: Inherits guest browsing, plus views global reservations, checks live room availability, and toggles room operational status (`ACTIVE` $\leftrightarrow$ `MAINTENANCE`).
  - **ADMIN**: Unrestricted administrative capabilities, including user directory inspection, property onboarding, room type creation, and room creation.

---

### 2. Non-Functional Requirements (NFR)

| ID | Category | Requirement Description | Implementation Strategy |
|---|---|---|---|
| **NFR-01** | **Architectural Isolation** | Services must be completely autonomous with zero shared codebases or direct shared databases. | Three standalone Maven projects with independent Spring Boot runtimes and dedicated PostgreSQL schemas. |
| **NFR-02** | **High Availability & Scalability** | Services must dynamically register and discover one another without hardcoded hostnames or IP addresses. | Netflix Eureka Service Discovery (`:8761`) with Spring Cloud LoadBalancer client-side routing. |
| **NFR-03** | **Security & Zero Trust** | Passwords must never be stored in plaintext. API communication must be secured statelessly. | BCrypt password hashing (work factor 10) and HMAC-SHA512 signed JWT bearer tokens. |
| **NFR-04** | **Data Integrity** | Concurrency conflicts must never corrupt room inventory or allow double bookings. | JPA transaction management with explicit overlap query validation before persistence. |
| **NFR-05** | **Platform Runtime** | Strict adherence to modern enterprise standards. | Java 21 LTS runtime across all services. |
| **NFR-06** | **Single Entry Point** | Frontend clients must interact with a single unified gateway URL. | Spring Cloud Gateway (`:8080`) providing CORS filtering and dynamic path-based routing. |
