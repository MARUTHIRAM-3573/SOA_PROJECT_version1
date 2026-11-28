# 04 - Microservice Deep-Dive & Responsibilities
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. User Service (`user-service`)
- **Port**: `8081`
- **Application Name**: `user-service`
- **Database**: `starlight_user_db`
- **Package Root**: `com.starlight.user`

#### Primary Responsibilities:
1. **User Identity Lifecycle**: Manages registration, credential verification, profile retrieval, and role allocation.
2. **Security & Cryptography**: Utilizes `BCryptPasswordEncoder` with a work factor of 10 to hash passwords before database persistence.
3. **Stateless JWT Minting**: Generates HMAC-SHA512 signed JSON Web Tokens containing claims (`userId`, `username`, `email`, `role`, `fullName`).
4. **Role Enforcement**: Implements `@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")` on administrative user endpoints while allowing public registration and login.

#### Core Components:
- `AuthController`: Handles `/api/auth/register` and `/api/auth/login`.
- `UserController`: Handles `/api/users/me`, `/api/users/{id}`, and `/api/users`.
- `AuthService` & `UserService`: Core business logic and DTO conversions.
- `JwtUtil`: Token encoding, expiration parsing, and claims extraction.
- `SecurityConfig`: Configures stateless `SecurityFilterChain` and permits public endpoints.

---

### 2. Room Service (`room-service`)
- **Port**: `8082`
- **Application Name**: `room-service`
- **Database**: `starlight_room_db`
- **Package Root**: `com.starlight.room`

#### Primary Responsibilities:
1. **Property Portfolio Management**: Models hotel resorts across different cities and countries, enforcing unique property codes (e.g., `SL-OCEAN`).
2. **Room Type Catalog**: Maintains categories of rooms with distinctive pricing (`basePrice`), adult/child capacities, and descriptive amenities.
3. **Physical Room Inventory**: Tracks individual room numbers (`101`, `102`, `201`), floor levels, and operational health status (`ACTIVE`, `MAINTENANCE`, `INACTIVE`).
4. **Maintenance & Housekeeping Control**: Exposes operational status toggling endpoints so staff can lock down compromised rooms without deleting historical records.

#### Core Components:
- `PropertyController`: Exposes `/api/properties` (CRUD for properties).
- `RoomTypeController`: Exposes `/api/room-types` (room categories).
- `RoomController`: Exposes `/api/rooms` and `/api/rooms/{id}/status`.
- `PropertyService`, `RoomTypeService`, `RoomService`: Business rules and duplicate code/number checks.

---

### 3. Booking Service (`booking-service`)
- **Port**: `8083`
- **Application Name**: `booking-service`
- **Database**: `starlight_booking_db`
- **Package Root**: `com.starlight.booking`

#### Primary Responsibilities:
1. **Dynamic Availability Engine**: Calculates available rooms for a given property and date range by inspecting active physical rooms and subtracting all overlapping confirmed/pending bookings.
2. **Double-Booking Prevention**: Validates candidate reservations using half-open date interval collision formulas at the transactional persistence layer. Returns HTTP 409 Conflict if an overlap occurs.
3. **Reservation State Machine**: Enforces valid status transitions:
   $$\text{PENDING} \longrightarrow \text{CONFIRMED} \longrightarrow \text{COMPLETED} \quad \text{or} \quad \text{CANCELLED}$$
4. **Soft Cancellation**: Transitions bookings to `CANCELLED`, records cancellation timestamp and user-provided reason, and instantly restores the room to future availability.
5. **Inter-Service Communication**: Consumes `RoomServiceClient` (Spring Cloud OpenFeign) to fetch room data from `room-service` over Eureka.

#### Core Components:
- `AvailabilityController`: Exposes `/api/availability`.
- `BookingController`: Exposes `/api/bookings`, `/api/bookings/user/{id}`, `/api/bookings/{id}/cancel`.
- `BookingService`: Mathematical date interval evaluation and reservation lifecycle.
- `RoomServiceClient`: Declarative Feign client targeting `room-service`.
