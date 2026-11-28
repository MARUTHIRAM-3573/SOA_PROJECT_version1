# Starlight Stays & Resorts — Startup & Execution Guide
## Service-Oriented Architecture (S004 / PS004)
**Target Platform**: Windows / macOS / Linux  
**Mandatory Prerequisites**:
- **Java 21 LTS** (`java -version`)
- **Apache Maven 3.9+** (`mvn -version`)
- **Node.js 18+ & npm 9+** (`node -v`, `npm -v`)
- **PostgreSQL 14+** (running on port `5432`)

---

### 1. PostgreSQL Database Initialization

Log into your local PostgreSQL instance (default port `5432`) using `psql` or pgAdmin and run the following commands to create the 3 service databases:

```sql
CREATE DATABASE starlight_user_db;
CREATE DATABASE starlight_room_db;
CREATE DATABASE starlight_booking_db;
```

#### Environment Variables (Optional / Defaults)
The Spring Boot microservices use the following default environment variables. If your local PostgreSQL credentials differ, you can export them or provide them in `.env`:

| Variable | Default Value | Description |
| :--- | :--- | :--- |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_USERNAME` | `postgres` | Database superuser |
| `DB_PASSWORD` | `postgres` (or your local password) | Database password |
| `EUREKA_SERVER_URL` | `http://localhost:8761/eureka/` | Service Registry endpoint |
| `JWT_SECRET` | `starlight-secret-key-32-bytes-minimum-hospitality-platform` | HMAC SHA signing secret |

---

### 2. Service Startup Order (CRITICAL)

Because microservices rely on the Discovery Server to locate each other and on the API Gateway to route traffic, you must start the services in the following sequence:

```
Step 1: Discovery Server (Port 8761) ──── Wait 10s
Step 2: Room Service (Port 8082)     ──── Wait 10s
Step 3: User Service (Port 8081)     ──── Wait 10s
Step 4: Booking Service (Port 8083)  ──── Wait 10s
Step 5: API Gateway (Port 8080)      ──── Wait 10s
Step 6: React Frontend (Port 5173)   ──── Ready
```

---

### 3. Step-by-Step Terminal Commands

Open separate terminal windows for each service. All paths are relative to the root project directory: `SOA PROJECT/`

#### Terminal 1 — Discovery Server (Eureka Registry)
```bash
cd backend/discovery-server
mvn spring-boot:run
```
*Wait until you see:* `Started DiscoveryServerApplication in ... seconds`  
*Verify in browser:* `http://localhost:8761` (Eureka Dashboard should open)

---

#### Terminal 2 — Room Service (Properties & Rooms)
```bash
cd backend/room-service
mvn spring-boot:run
```
*Wait until you see:* `Started RoomServiceApplication in ... seconds`  
*Note:* Automatically seeds Maui Ocean Resort and Aspen Mountain Lodge with rooms.

---

#### Terminal 3 — User Service (Authentication & JWT)
```bash
cd backend/user-service
mvn spring-boot:run
```
*Wait until you see:* `Started UserServiceApplication in ... seconds`  
*Note:* Automatically seeds Admin, Staff, and Guest user accounts.

---

#### Terminal 4 — Booking Service (Reservations & Availability)
```bash
cd backend/booking-service
mvn spring-boot:run
```
*Wait until you see:* `Started BookingServiceApplication in ... seconds`  
*Note:* Connects to Eureka and establishes OpenFeign clients for Room Service.

---

#### Terminal 5 — API Gateway (Central Routing & Reverse Proxy)
```bash
cd backend/api-gateway
mvn spring-boot:run
```
*Wait until you see:* `Started ApiGatewayApplication in ... seconds`  
*Check:* Netty started on port `8080`.

---

#### Terminal 6 — React Client (Frontend User Interface)
```bash
cd frontend
npm install
npm run dev
```
*Open your browser:* `http://localhost:5173`

---

### 4. Default Seed Accounts for Local Demonstration

| Role | Username | Password | Permissions |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin` | `admin123` | Full access: Add properties, room types, rooms, view all reservations |
| **STAFF** | `staff` | `staff123` | Operational access: View reservations, update room status |
| **GUEST** | `guest` | `guest123` | Customer access: Search availability, create bookings, cancel own bookings |

---

### 5. Automated Verification Script

To execute the automated 14-point live verification script on Windows PowerShell:
```powershell
powershell -ExecutionPolicy Bypass -File test_flow.ps1
```

This script executes:
1. Admin login & JWT verification
2. New guest registration
3. Guest login
4. Property discovery through Gateway
5. Availability calculation for date range
6. Booking creation
7. Real-time availability exclusion
8. Overlapping reservation attempt $\rightarrow$ **HTTP 409 Conflict**
9. User booking retrieval
10. Booking cancellation
11. Real-time availability restoration
12. Unauthorized request blocking
13. Role-based privilege enforcement
14. Administrative property creation

---

### 6. Postman Testing

1. Launch Postman.
2. Click **Import** $\rightarrow$ select `docs/testing/starlight_stays_postman_collection.json`.
3. Click **Import** $\rightarrow$ select `docs/testing/starlight_stays_postman_environment.json`.
4. Set the active environment to `Starlight Stays Local Environment`.
5. Run the collection using the Postman Runner. All tests will pass sequentially.

---

### 7. Port Reference Summary

| Service | Port | Protocol | Ownership / Responsibility |
| :--- | :--- | :--- | :--- |
| **Eureka Discovery** | `8761` | HTTP | Service registry & health monitoring |
| **API Gateway** | `8080` | HTTP / Netty | Reverse proxy, dynamic routing, CORS |
| **User Service** | `8081` | HTTP / Tomcat | Authentication, JWT, Roles, User profiles |
| **Room Service** | `8082` | HTTP / Tomcat | Properties, Room types, Physical rooms |
| **Booking Service** | `8083` | HTTP / Tomcat | Reservations, Overlap prevention, Availability |
| **PostgreSQL** | `5432` | TCP | 3 service-isolated databases |
| **React + Vite** | `5173` | HTTP | Student-facing modern hospitality UI |
