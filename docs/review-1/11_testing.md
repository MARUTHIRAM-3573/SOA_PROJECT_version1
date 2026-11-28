# 11 - Testing Strategy, Execution & Verification Report
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. Multi-Tier Testing Philosophy
The Starlight Stays platform is verified across three distinct testing tiers:
1. **Isolated Service Unit Tests**: JUnit 5 + Mockito validating core business logic, domain validations, exception boundaries, and mathematical date collision rules in isolation without external dependencies.
2. **Spring Boot Integration Tests**: Verifying application context bootstrapping, JPA entity mappings, Eureka client registrations, and repository query logic.
3. **End-to-End Gateway Integration Flow**: Live automated verification (`test_flow.ps1`) executing real HTTP requests through the Spring Cloud API Gateway (`:8080`) across all live microservice daemons.

---

### 2. Automated Test Suite Execution Results

#### 2.1 Booking Service (`backend/booking-service`)
- **Command**: `mvn test`
- **Total Tests**: 10
- **Passed**: 10
- **Failed**: 0
- **Errors**: 0

| Test Class | Test Name | Key Scenario Verified | Outcome |
|---|---|---|:---:|
| `BookingServiceApplicationTests` | `contextLoads()` | Verifies Spring application context and Eureka client bootstrap | **PASSED** |
| `BookingServiceTest` | `testCreateBooking_Success` | Creates new confirmed booking with reference `SL-2026-XXXXXXXX` | **PASSED** |
| `BookingServiceTest` | `testCreateBooking_OverlappingDates_ThrowsConflict409` | **June 10-15 vs June 12-14**: Correctly throws `ConflictException` (HTTP 409) | **PASSED** |
| `BookingServiceTest` | `testCreateBooking_AdjacentBoundaryDate_Allowed` | **June 10-15 vs June 15-18**: Adjacent check-in on previous check-out date is **ALLOWED** | **PASSED** |
| `BookingServiceTest` | `testCreateBooking_InvalidDates_CheckInAfterCheckOut` | Throws `BadRequestException` when check-in $\ge$ check-out | **PASSED** |
| `BookingServiceTest` | `testCreateBooking_RoomInMaintenance_ThrowsConflict` | Rejects booking when room status is `MAINTENANCE` | **PASSED** |
| `BookingServiceTest` | `testCancelBooking_Success` | Soft cancellation changes status to `CANCELLED` and saves cancellation reason | **PASSED** |
| `BookingServiceTest` | `testCancelBooking_AlreadyCancelled_ThrowsBadRequest` | Prevents redundant cancellation on already cancelled reservation | **PASSED** |
| `BookingServiceTest` | `testGetBookingById_Success` | Retrieves booking details by ID | **PASSED** |
| `BookingServiceTest` | `testGetBookingById_NotFound` | Non-existent ID throws `ResourceNotFoundException` (HTTP 404) | **PASSED** |

---

#### 2.2 User Service (`backend/user-service`)
- **Command**: `mvn test`
- **Total Tests**: 8
- **Passed**: 8
- **Failed**: 0
- **Errors**: 0

| Test Class | Test Name | Key Scenario Verified | Outcome |
|---|---|---|:---:|
| `UserServiceApplicationTests` | `contextLoads()` | Verifies Spring application context and security filter chain | **PASSED** |
| `UserServiceTest` | `testRegisterUser_Success` | Hashes password with BCrypt and creates new user | **PASSED** |
| `UserServiceTest` | `testRegisterUser_DuplicateUsername_ThrowsConflict` | Duplicate username throws `ConflictException` (HTTP 409) | **PASSED** |
| `UserServiceTest` | `testLogin_Success` | Valid credentials generate valid HMAC-SHA512 JWT | **PASSED** |
| `UserServiceTest` | `testLogin_InvalidPassword_ThrowsBadCredentials` | Bad password throws `BadCredentialsException` (HTTP 401) | **PASSED** |
| `UserServiceTest` | `testGetUserById_Success` | Retrieves `UserDto` without exposing password hash | **PASSED** |
| `UserServiceTest` | `testGetUserById_NotFound` | Non-existent user ID throws `ResourceNotFoundException` (HTTP 404) | **PASSED** |
| `UserServiceTest` | `testJwtUtil_TokenLifecycle` | Validates token generation, claim extraction, and tamper detection | **PASSED** |

---

#### 2.3 Room Service (`backend/room-service`)
- **Command**: `mvn test`
- **Total Tests**: 6
- **Passed**: 6
- **Failed**: 0
- **Errors**: 0

| Test Class | Test Name | Key Scenario Verified | Outcome |
|---|---|---|:---:|
| `RoomServiceApplicationTests` | `contextLoads()` | Verifies JPA entity scanning and repository creation | **PASSED** |
| `RoomServiceTest` | `testGetActiveProperties` | Retrieves active properties (e.g. Maui Ocean Resort) | **PASSED** |
| `RoomServiceTest` | `testGetPropertyById_NotFound` | Non-existent property throws `ResourceNotFoundException` (HTTP 404) | **PASSED** |
| `RoomServiceTest` | `testGetRoomsByProperty` | Retrieves physical rooms enriched with property and type names | **PASSED** |
| `RoomServiceTest` | `testUpdateRoomStatus_Success` | Updates room status (`ACTIVE` $\to$ `MAINTENANCE`) | **PASSED** |
| `RoomServiceTest` | `testGetRoomById_NotFound` | Non-existent room throws `ResourceNotFoundException` (HTTP 404) | **PASSED** |

---

### 3. Live API Gateway Integration Test Suite (`test_flow.ps1`)
- **Execution Target**: `http://localhost:8080` (Spring Cloud Gateway)
- **Status**: **14/14 Steps PASSED (Exit Code: 0)**

```
==========================================================
STARLIGHT STAYS & RESORTS - LIVE SOA INTEGRATION VERIFICATION
==========================================================
[1] Logging in as pre-seeded Admin via Gateway...               [PASS]
[2] Registering new guest user: traveler_3789 via Gateway...    [PASS]
[3] Logging in as new guest user via Gateway...                 [PASS]
[4] Querying properties via API Gateway (/api/properties)...    [PASS]
[5] Checking availability at Property 1 (2026-10-10 to 10-15)...[PASS] (5 rooms found)
[6] Creating booking for Room 1 (2026-10-10 to 2026-10-15)...   [PASS] (CONFIRMED)
[7] Verifying room is excluded from availability search...      [PASS] (Excluded)
[8] Attempting overlapping booking (2026-10-12 to 2026-10-14)...[PASS] (HTTP 409 Conflict)
[9] Fetching User Bookings (/api/bookings/user/10)...           [PASS] (1 booking found)
[10] Cancelling Booking 5 (/api/bookings/5/cancel)...           [PASS] (CANCELLED)
[11] Verifying inventory release after cancellation...          [PASS] (Room available again)
[12] Testing Unauthorized access (/api/users/me without JWT)... [PASS] (HTTP 403/401 Rejected)
[13] Testing Role-based Authorization (Guest trying Admin)...   [PASS] (HTTP 400/403 Forbidden)
[14] Testing Admin capability to create a new Property...       [PASS] (Admin property created)
==========================================================
ALL 14 LIVE INTEGRATION TESTS PASSED PERFECTLY!
==========================================================
```

---

### 4. Critical Double-Booking Verification Proof

#### Test Case A: Overlapping Dates Collision
- **Existing Active Reservation**: June 10, 2026 $\to$ June 15, 2026
- **Candidate Reservation**: June 12, 2026 $\to$ June 14, 2026
- **Collision Evaluation**:
  $$S_1 (10) < E_2 (14) \quad \text{AND} \quad E_1 (15) > S_2 (12) \implies \text{TRUE (CONFLICT)}$$
- **Actual Server Response**: `HTTP 409 Conflict` (Double booking rejected).

#### Test Case B: Adjacent Boundary Booking
- **Existing Active Reservation**: June 10, 2026 $\to$ June 15, 2026
- **Candidate Reservation**: June 15, 2026 $\to$ June 18, 2026
- **Collision Evaluation**:
  $$S_1 (10) < E_2 (18) \quad [\text{TRUE}] \quad \text{AND} \quad E_1 (15) > S_2 (15) \quad [\text{FALSE}]$$
  $$\text{TRUE} \land \text{FALSE} \implies \text{FALSE (NO CONFLICT)}$$
- **Actual Server Response**: `HTTP 201 Created` (Allowed seamlessly).
