# STARLIGHT STAYS & RESORTS
## Review 2 Implementation, Verification & Rubric Demonstration Report

**Project Code:** S004 / PS004  
**Course:** Service-Oriented Architecture (SOA)  
**System:** Multi-Property Hospitality Reservation & Management System  
**Date:** October 2026  
**Status:** Verification Complete — All Services Operational  

---

## 1. Executive Summary of Improvements

Following the comprehensive Review 1 project audit, all identified vulnerabilities, gaps, and architectural limitations were systematically resolved across all 5 microservices, the API Gateway, and the React frontend.

| Defect / Vulnerability in Review 1 | Root Cause | Implemented Solution in Review 2 | Verification Status |
|---|---|---|---|
| **Public Registration Privilege Escalation** | Registration DTO allowed clients to pass `role: ADMIN` which was persisted to the database. | `AuthService.register()` hardcodes `Role.GUEST`. Administrative role promotion isolated to dedicated `PUT /api/users/{id}/role` endpoint guarded by `@PreAuthorize("hasRole('ADMIN')")`. | **VERIFIED** (Unit test + Integration test thwarting `"role": "ADMIN"`) |
| **Header Spoofing / Missing Token Validation at Gateway** | Gateway routed requests without inspecting JWT validity or stripping client-controlled identity headers (`X-User-Id`, `X-User-Role`). | Added `AuthenticationFilter` and `JwtValidator` in API Gateway. Strips all incoming `X-User-*` headers, validates HMAC-SHA256 signature, expiry, structure, and injects verified claims + `X-Gateway-Auth`. | **VERIFIED** (13 tests in `api-gateway`) |
| **Direct Backend Port Access Vulnerability** | Direct requests to port 8082 (`room-service`) and 8083 (`booking-service`) bypassed Gateway security without checking roles or tokens. | Downstream `SecurityInterceptor` validates internal `X-Gateway-Auth` token from Gateway OR validates direct Bearer JWT. Forged client headers without trust token are discarded. | **VERIFIED** (9 tests in `room-service`, 12 tests in `booking-service`) |
| **Booking Ownership (BOLA / IDOR) Flaw** | Guests could view, create, or cancel bookings for other user IDs by altering URL parameters or request bodies. | Enforced resource ownership in `BookingController`: Guests can only reserve for `authenticatedUserId`, view their own bookings, and cancel their own bookings. Admins/Staff retain operational override. | **VERIFIED** (Tested across 4 dedicated security test cases) |
| **Concurrency & Double-Booking Race Condition** | Relied on single-JVM Java `public synchronized` method with `READ_COMMITTED` isolation, vulnerable across clustered instances. | Implemented PostgreSQL database-level transactional advisory locking (`pg_advisory_xact_lock(:roomId)`) combined with per-room striped locks. Overlapping queries serialize deterministically across multi-node deployments. | **VERIFIED** (Multi-threaded `BookingConcurrencyTest` passing) |
| **Information Disclosure in Error Responses** | Generic exception handlers returned raw server exceptions and stack traces to clients. | Sanitized `GlobalExceptionHandler` across all services. Structured JSON error schema (`timestamp`, `status`, `error`, `message`, `path`) without leaking internal secrets or database traces. | **VERIFIED** |
| **Lack of Automated Testing** | Zero automated tests existed in frontend; incomplete security tests in backend. | Installed Vitest & React Testing Library (7 tests passing). Added 35 new backend security, ownership, and concurrency tests (total 69 backend tests passing). | **VERIFIED** (100% test pass rate) |

---

## 2. Microservice Architecture & Security Trust Model

```
                    ┌─────────────────────────┐
                    │      React + Vite       │
                    │   Frontend (Port 5173)  │
                    └────────────┬────────────┘
                                 │ HTTP (Bearer JWT)
                                 ▼
                    ┌─────────────────────────┐
                    │   Spring Cloud Gateway  │
                    │       (Port 8080)       │
                    │                         │
                    │ 1. Strip X-User-*       │
                    │ 2. Validate JWT (HMAC)  │
                    │ 3. Check Route RBAC     │
                    │ 4. Inject Verified Info │
                    │ 5. Set X-Gateway-Auth   │
                    └────────────┬────────────┘
                                 │
         ┌───────────────────────┼───────────────────────┐
         │ lb://user-service     │ lb://room-service     │ lb://booking-service
         ▼                       ▼                       ▼
┌──────────────────┐    ┌──────────────────┐    ┌──────────────────┐
│   User Service   │    │   Room Service   │    │ Booking Service  │
│   (Port 8081)    │    │   (Port 8082)    │    │   (Port 8083)    │
│                  │    │                  │    │                  │
│ • Spring Security│    │ • Security Inter-│    │ • Security Inter-│
│ • BCrypt Hashing │    │   ceptor         │    │   ceptor         │
│ • Public GUEST   │    │ • Admin/Staff RBAC│   │ • Ownership BOLA │
│ • Admin Promotion│    │ • Public Catalog │    │ • pg_advisory_   │
│                  │    │                  │    │   xact_lock      │
└────────┬─────────┘    └────────┬─────────┘    └────────┬─────────┘
         │                       ▲                       │
         │                       └────── OpenFeign ──────┘
         ▼                                  ▼
  [starlight_user_db]               [starlight_room_db]     [starlight_booking_db]
```

---

## 3. Review 2 Rubric Mapping

| Rubric Category | Implemented Improvements | Relevant Files | Test Verification | Evidence / Demonstrable Output |
|---|---|---|---|---|
| **1. Microservices, Discovery & Configuration** | • Eureka service discovery operational across all 5 services.<br>• Gateway dynamic load-balancing (`lb://`).<br>• OpenFeign inter-service communication between `booking-service` and `room-service`.<br>• Configured timeouts (`connectTimeout: 5000ms`, `readTimeout: 5000ms`).<br>• Externalized credentials via environment variables. | `discovery-server/src/main/resources/application.yml`<br>`api-gateway/src/main/resources/application.yml`<br>`booking-service/src/main/java/com/starlight/booking/client/RoomServiceClient.java`<br>`booking-service/src/main/java/com/starlight/booking/security/FeignClientInterceptor.java` | `ApiGatewayApplicationTests`<br>`UserServiceApplicationTests`<br>`RoomServiceApplicationTests`<br>`BookingServiceApplicationTests`<br>`test_flow.ps1` (Steps 1–6) | Eureka Dashboard at `http://localhost:8761` shows `API-GATEWAY`, `USER-SERVICE`, `ROOM-SERVICE`, `BOOKING-SERVICE` registered `UP`. |
| **2. JWT Authentication & Security** | • Eliminates registration privilege escalation (forces `GUEST`).<br>• Secure role assignment restricted to `@PreAuthorize("hasRole('ADMIN')")`.<br>• Gateway `AuthenticationFilter` and `JwtValidator` validate token signature, expiration, structure, and claims.<br>• Downstream services enforce trust model via `X-Gateway-Auth` or direct JWT validation.<br>• Client header spoofing prevented. | `user-service/.../AuthService.java`<br>`user-service/.../UserController.java`<br>`api-gateway/.../AuthenticationFilter.java`<br>`api-gateway/.../JwtValidator.java`<br>`booking-service/.../SecurityInterceptor.java`<br>`room-service/.../SecurityInterceptor.java` | `JwtValidatorTest` (6 tests)<br>`AuthenticationFilterTest` (6 tests)<br>`UserServiceTest` (11 tests)<br>`UserControllerTest` (5 tests)<br>`RoomSecurityTest` (9 tests)<br>`BookingSecurityAndOwnershipTest` (12 tests) | 401 Unauthorized returned for missing/expired/tampered tokens.<br>403 Forbidden returned for unauthorized operations.<br>Pass-through for valid JWT. |
| **3. API Gateway & Authorization** | • Centralized routing for all 7 API endpoints.<br>• Inbound forged header stripping.<br>• Route-level RBAC: Admin-only (`POST /api/properties`, `POST /api/rooms`, `POST /api/room-types`), Staff/Admin (`PATCH /api/rooms/*/status`, `GET /api/bookings`).<br>• BOLA / IDOR protection: Guests cannot create bookings for other user IDs or view/cancel foreign bookings.<br>• CORS support for React/Vite. | `api-gateway/.../AuthenticationFilter.java`<br>`booking-service/.../BookingController.java`<br>`room-service/.../SecurityInterceptor.java` | `AuthenticationFilterTest`<br>`BookingSecurityAndOwnershipTest`<br>`test_flow.ps1` (Steps 12, 13, 15, 16) | Genuine HTTP 403 returned on unauthorized property creation and cross-user booking cancellation. |
| **4. Testing, Reliability & Concurrency** | • Distributed booking concurrency with PostgreSQL `pg_advisory_xact_lock(:roomId)`.<br>• Rejection of invalid date ranges and overlapping reservations.<br>• Immediate inventory restoration upon cancellation.<br>• Unit, security, and multi-threaded concurrency tests.<br>• Frontend component and routing tests with Vitest. | `booking-service/.../BookingService.java`<br>`booking-service/.../BookingRepository.java`<br>`booking-service/.../BookingConcurrencyTest.java`<br>`frontend/src/test/auth.test.jsx`<br>`frontend/src/test/booking.test.jsx` | • 69 Backend Tests: 100% Passed<br>• 7 Frontend Tests: 100% Passed<br>• 16 Live Integration Tests: 100% Passed | Multi-threaded concurrency test verifies exactly 1 reservation succeeds under concurrent booking race conditions. |

---

## 4. Test Execution Summary

### A. Backend Test Results (Maven surefire)
```
Reactor Summary for starlight-backend-aggregator 1.0.0-SNAPSHOT:
discovery-server ................................... SUCCESS [ 1 test ]
api-gateway ........................................ SUCCESS [ 13 tests ]
user-service ....................................... SUCCESS [ 17 tests ]
room-service ....................................... SUCCESS [ 15 tests ]
booking-service .................................... SUCCESS [ 23 tests ]
starlight-backend-aggregator ....................... SUCCESS
------------------------------------------------------------------------
Total Backend Tests: 69 | Passed: 69 | Failed: 0 | Skipped: 0
BUILD SUCCESS
```

### B. Frontend Test Results (Vitest / React Testing Library)
```
 ✓ src/test/auth.test.jsx (6 tests)
 ✓ src/test/booking.test.jsx (1 test)

Test Files  2 passed (2)
     Tests  7 passed (7)
Duration    2.46s
```

### C. Frontend Production Build
```
vite v8.3.0 building client environment for production...
transforming...
✓ 41 modules transformed.
dist/index.html                   0.50 kB
dist/assets/index-D48OUQ3T.css    0.45 kB
dist/assets/index-D_8QnpTK.js   276.94 kB
✓ built in 199ms
```

---

## 5. Demonstration Guide

### Step 1: Start PostgreSQL and Seed Databases
Ensure PostgreSQL is active on port 5432 with the three service databases:
`starlight_user_db`, `starlight_room_db`, `starlight_booking_db`.

### Step 2: Launch Backend Microservices
Run each service in separate terminal windows:
```powershell
# Terminal 1 - Discovery Server
cd backend/discovery-server; mvn spring-boot:run

# Terminal 2 - API Gateway
cd backend/api-gateway; mvn spring-boot:run

# Terminal 3 - User Service
cd backend/user-service; mvn spring-boot:run

# Terminal 4 - Room Service
cd backend/room-service; mvn spring-boot:run

# Terminal 5 - Booking Service
cd backend/booking-service; mvn spring-boot:run
```

### Step 3: Run the Live SOA Integration Verification
Run the 16-step automated integration test script:
```powershell
.\test_flow.ps1
```

### Step 4: Launch Frontend
```bash
cd frontend
npm run dev
```
Open browser at `http://localhost:5173`.
Log in as:
- **Admin:** `admin` / `admin123`
- **Staff:** `staff` / `staff123`
- **Guest:** Register a new guest account.
