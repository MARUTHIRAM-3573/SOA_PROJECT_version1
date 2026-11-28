# 13 - Review 1 Live Demonstration Flow (20 Steps)
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### Demonstration Overview
This 20-step structured walkthrough provides an examiner-ready demonstration of the Starlight Stays & Resorts multi-property hospitality reservation platform. Follow each step sequentially using the browser frontend (`http://localhost:5173`), the Eureka dashboard (`http://localhost:8761`), and terminal/browser devtools.

---

### Step-by-Step Demonstration Script

#### Step 1: Open Frontend
- **Action**: Navigate to `http://localhost:5173` in Google Chrome or any modern web browser.
- **Verification**: The luxury dark-themed Starlight Stays & Resorts homepage loads with the navigation header, resort showcase, and active properties catalog.

---

#### Step 2: Register Guest
- **Action**: Click **Register** in the top navigation bar. Fill in the form:
  - **Full Name**: `Jane Doe`
  - **Username**: `jane_traveler`
  - **Email**: `jane.doe@example.com`
  - **Phone**: `+1-555-0199`
  - **Password**: `password123`
- **Click**: **Create Account**.
- **Explanation**: The form dispatches `POST /api/auth/register` to the API Gateway (`:8080`), which routes it to `user-service` (`:8081`). `user-service` securely hashes the password with BCrypt (work factor 10) and persists the record into `starlight_user_db`.

---

#### Step 3: Login
- **Action**: On the Login screen, enter:
  - **Username / Email**: `jane_traveler`
  - **Password**: `password123`
- **Click**: **Sign In**.
- **Explanation**: The API Gateway forwards the credentials to `/api/auth/login`. Spring Security authenticates the password against the BCrypt hash.

---

#### Step 4: Receive / Use JWT
- **Action**: Open Browser DevTools (F12) $\to$ **Application** tab $\to$ **Local Storage** $\to$ `http://localhost:5173`.
- **Verification**: Inspect the stored item `token`:
  - Starts with `eyJhbGciOiJIUzUxMiJ9...` (HMAC-SHA512 signed token).
  - Inspect the decoded payload to observe claims: `userId`, `sub: "jane_traveler"`, `role: "GUEST"`.
  - Notice the top navbar now displays `Welcome, Jane Doe (GUEST)` with a **My Bookings** link.

---

#### Step 5: Browse Properties
- **Action**: Click **Properties** in the navigation bar.
- **Verification**:
  - The UI displays cards for our premier properties:
    - *Starlight Ocean Resort & Spa* (Maui, Hawaii)
    - *Starlight Alpine Mountain Lodge* (Aspen, Colorado)
    - *Starlight Lake Tahoe Lodge* (South Lake Tahoe, CA)
  - Notice that all property images, addresses, and contacts are dynamically retrieved via `GET /api/properties` through the API Gateway.

---

#### Step 6: Search Room Availability
- **Action**: Click **Bookings / Check Availability** (or click **Book Now** on *Starlight Ocean Resort & Spa*).
- **Inputs**:
  - **Property**: Select `Starlight Ocean Resort & Spa`.
  - **Check-In Date**: Choose a future date, e.g., `2026-10-10`.
  - **Check-Out Date**: Choose `2026-10-15` (5 nights).
- **Click**: **Search Available Rooms**.
- **Verification**:
  - The system dynamically calculates available rooms and displays Room `101` (*Deluxe Oceanfront Suite*), showing `$350.00 / night`, `Total for 5 nights: $1,750.00`.

---

#### Step 7: Book Room
- **Action**: Click **Book Room 101**.
- **Modal Input**: Verify guest name `Jane Doe` and email `jane.doe@example.com` are pre-filled.
- **Click**: **Confirm Reservation**.
- **Verification**:
  - A success banner appears with a generated reference code: `SL-2026-XXXXXXXX`.
  - Status is displayed as **CONFIRMED**.

---

#### Step 8: View Booking
- **Action**: Click **My Bookings** in the top navigation bar.
- **Verification**:
  - The reservation is listed with Booking Reference, Property Name, Room `101`, Dates `2026-10-10` to `2026-10-15`, Total Price `$1750.00`, and badge status `CONFIRMED`.

---

#### Step 9: Attempt Overlapping Booking
- **Action**: Click **Bookings / Availability** again.
- **Inputs**:
  - **Property**: `Starlight Ocean Resort & Spa`
  - **Check-In Date**: Select `2026-10-12` (Inside the previous reservation).
  - **Check-Out Date**: Select `2026-10-14`.
- **Search & Observe**: Room `101` is automatically excluded from search results because it is already booked.
- **Direct Collision Test**: Attempt to force a booking for Room `101` on these overlapping dates (or via direct API call `POST /api/bookings`).

---

#### Step 10: Demonstrate HTTP 409 Conflict
- **Verification**:
  - The server strictly rejects the overlapping booking attempt with **HTTP 409 Conflict**:
    `"Room is already booked for the selected dates. Please choose different dates or another room."`
  - This demonstrates **mathematical double-booking prevention** under half-open interval rules ($S_1 < E_2 \land E_1 > S_2$).

---

#### Step 11: Cancel Booking
- **Action**: Return to **My Bookings** (`/my-bookings`).
- **Click**: **Cancel Booking** on the confirmed reservation for Room `101`.
- **Prompt**: When prompted for a cancellation reason, enter: `Flight rescheduled`.
- **Verification**:
  - The booking status immediately transitions from `CONFIRMED` $\to$ `CANCELLED`.
  - The cancellation reason is permanently attached to the audit record.

---

#### Step 12: Search Availability Again
- **Action**: Return to **Bookings / Check Availability**.
- **Inputs**:
  - **Property**: `Starlight Ocean Resort & Spa`
  - **Check-In Date**: `2026-10-10`
  - **Check-Out Date**: `2026-10-15`
- **Click**: **Search Available Rooms**.

---

#### Step 13: Show Room Becomes Available
- **Verification**:
  - Room `101` is immediately back in the search results!
  - This proves the non-destructive state transition instantly released the inventory back to the active pool without requiring any manual database interventions.

---

#### Step 14: Login as ADMIN
- **Action**: Click **Logout**, then click **Login**.
- **Inputs**:
  - **Username**: `admin`
  - **Password**: `admin123`
- **Click**: **Sign In**.
- **Verification**:
  - Navigation bar displays `Welcome, System Administrator (ADMIN)` and displays the privileged **Dashboard** link.

---

#### Step 15: Demonstrate Administrative Functionality
- **Action**: Click **Dashboard** (`/admin`).
- **Demonstrate**:
  1. **KPI Metrics Cards**: Total Active Properties (3), Operational Rooms (15), System Bookings, and Total Users.
  2. **User Management Directory**: Click **User Accounts** tab to view all registered users with their roles (`ADMIN`, `STAFF`, `GUEST`). Note that password hashes are securely redacted.
  3. **Operational Room Status Management**: Click **Room Management** tab. Locate Room `101` and toggle status from `ACTIVE` to `MAINTENANCE`.
  4. **Instant Quarantine Effect**: Switch back to availability search; Room `101` is immediately blocked from guest searches while under maintenance!

---

#### Step 16: Show Eureka Dashboard
- **Action**: Open a new browser tab and navigate to `http://localhost:8761`.
- **Verification**:
  - Explain the **Netflix Eureka Service Discovery Registry**:
  - Point out the 4 registered application instances under **Instances currently registered with Eureka**:
    - `API-GATEWAY` (Port 8080)
    - `USER-SERVICE` (Port 8081)
    - `ROOM-SERVICE` (Port 8082)
    - `BOOKING-SERVICE` (Port 8083)
  - Explain that all instances send automatic heartbeats every 30 seconds.

---

#### Step 17: Explain API Gateway
- **Action**: Bring up `backend/api-gateway/src/main/resources/application.yml` in IDE or slides.
- **Explanation**:
  - The Gateway acts as the single reverse proxy on port `8080`.
  - Explain path-based predicates:
    - `/api/auth/**` & `/api/users/**` $\to$ `lb://user-service`
    - `/api/properties/**`, `/api/room-types/**`, `/api/rooms/**` $\to$ `lb://room-service`
    - `/api/bookings/**` & `/api/availability/**` $\to$ `lb://booking-service`
  - Explain `lb://` syntax: Gateway delegates instance resolution to Spring Cloud LoadBalancer, avoiding static IP addresses.

---

#### Step 18: Explain Microservice Separation
- **Action**: Show the directory structure:
  - `backend/discovery-server`
  - `backend/api-gateway`
  - `backend/user-service`
  - `backend/room-service`
  - `backend/booking-service`
- **Explanation**:
  - Each microservice is a completely independent Maven project with its own Java 21 compilation artifact.
  - Failure in one service (e.g. room inventory) does not crash user authentication.

---

#### Step 19: Explain Separate Databases
- **Action**: Open pgAdmin or terminal to inspect PostgreSQL.
- **Show**:
  - `starlight_user_db` $\to$ owns `users` table.
  - `starlight_room_db` $\to$ owns `properties`, `room_types`, `rooms` tables.
  - `starlight_booking_db` $\to$ owns `bookings` table.
- **Explanation**:
  - Emphasize the **Database-per-Service** design pattern.
  - Explain that no microservice connects to another microservice's database. Cross-service data is fetched exclusively through HTTP APIs.

---

#### Step 20: Explain Inter-Service Communication
- **Action**: Open `backend/booking-service/.../client/RoomServiceClient.java` and `BookingService.java`.
- **Explanation**:
  - Explain how `booking-service` invokes `room-service` using **Spring Cloud OpenFeign**.
  - Show how `RoomServiceClient` uses `@FeignClient(name = "room-service")` without hardcoded URLs.
  - Show how `BookingService` verifies room existence, active status, property affiliation, and base price at runtime through this inter-service communication channel.
