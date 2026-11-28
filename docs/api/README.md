# Comprehensive REST API Specification
## Starlight Stays & Resorts (SOA S004 / PS004)
**Base Gateway URL**: `http://localhost:8080`  
**Authentication**: Bearer Token (`Authorization: Bearer <jwt>`) on protected endpoints.  

---

### 1. Authentication & Identity (`user-service`)

#### 1.1 Register User
- **Method**: `POST`
- **Path**: `/api/auth/register`
- **Access**: Public
- **Request Body**:
  ```json
  {
    "username": "jane_doe",
    "email": "jane@example.com",
    "password": "password123",
    "fullName": "Jane Doe",
    "phone": "+1-555-0199",
    "role": "GUEST"
  }
  ```
- **Responses**:
  - `201 Created`: Returns created `UserDto` without password.
  - `400 Bad Request`: Validation failure (e.g. invalid email format, short password).
  - `409 Conflict`: Username or email already registered.

#### 1.2 User Login
- **Method**: `POST`
- **Path**: `/api/auth/login`
- **Access**: Public
- **Request Body**:
  ```json
  {
    "usernameOrEmail": "jane_doe",
    "password": "password123"
  }
  ```
- **Responses**:
  - `200 OK`:
    ```json
    {
      "token": "eyJhbGciOiJIUzUxMiJ9...",
      "type": "Bearer",
      "user": {
        "id": 4,
        "username": "jane_doe",
        "email": "jane@example.com",
        "fullName": "Jane Doe",
        "role": "GUEST"
      }
    }
    ```
  - `401 Unauthorized`: Invalid credentials.

#### 1.3 Get Current User Profile
- **Method**: `GET`
- **Path**: `/api/users/me`
- **Access**: Authenticated (Any Role)
- **Headers**: `Authorization: Bearer <token>`
- **Responses**:
  - `200 OK`: Current `UserDto`.
  - `403 Forbidden` / `401 Unauthorized`: Missing or invalid JWT.

#### 1.4 Get All Users (Admin Directory)
- **Method**: `GET`
- **Path**: `/api/users`
- **Access**: Staff / Admin (`ROLE_ADMIN`, `ROLE_STAFF`)
- **Headers**: `Authorization: Bearer <token>`
- **Responses**:
  - `200 OK`: Array of `UserDto` objects (excluding password hashes).
  - `403 Forbidden`: Authenticated user lacks required staff/admin authority.

---

### 2. Properties & Rooms (`room-service`)

#### 2.1 Get All Properties
- **Method**: `GET`
- **Path**: `/api/properties?activeOnly=true`
- **Access**: Public
- **Responses**:
  - `200 OK`: Array of `PropertyDto` objects.

#### 2.2 Get Property by ID
- **Method**: `GET`
- **Path**: `/api/properties/{id}`
- **Access**: Public
- **Responses**:
  - `200 OK`: `PropertyDto`.
  - `404 Not Found`: Property ID does not exist.

#### 2.3 Create Property
- **Method**: `POST`
- **Path**: `/api/properties`
- **Access**: Admin Role (`ROLE_ADMIN`)
- **Headers**: `Authorization: Bearer <token>`
- **Request Body**:
  ```json
  {
    "name": "Starlight Grand Canyon Retreat",
    "code": "SL-CANYON-01",
    "description": "Pristine canyon luxury retreat with rim-side private chalets",
    "address": "100 Canyon Rim Rd",
    "city": "Grand Canyon",
    "state": "AZ",
    "country": "USA",
    "contactEmail": "canyon@starlightstays.com",
    "contactPhone": "+1-928-555-0100",
    "active": true
  }
  ```
- **Responses**:
  - `201 Created`: Created `PropertyDto`.
  - `400 Bad Request`: Validation failure.
  - `409 Conflict`: Property with same code already exists.

#### 2.4 Get Room Types by Property
- **Method**: `GET`
- **Path**: `/api/room-types?propertyId={propertyId}`
- **Access**: Public
- **Responses**:
  - `200 OK`: Array of `RoomTypeDto` objects (e.g. Deluxe Oceanfront Suite, Presidential Penthouse).

#### 2.5 Create Room Type
- **Method**: `POST`
- **Path**: `/api/room-types`
- **Access**: Admin Role (`ROLE_ADMIN`)
- **Headers**: `Authorization: Bearer <token>`
- **Request Body**:
  ```json
  {
    "propertyId": 1,
    "name": "Ocean View Villa",
    "code": "OVV-01",
    "description": "Private villa with infinity plunge pool",
    "basePrice": 650.00,
    "capacityAdults": 4,
    "capacityChildren": 2,
    "active": true
  }
  ```
- **Responses**:
  - `201 Created`: Created `RoomTypeDto`.
  - `404 Not Found`: Property ID does not exist.

#### 2.6 Get Physical Rooms
- **Method**: `GET`
- **Path**: `/api/rooms?propertyId={propertyId}&status={ACTIVE|MAINTENANCE|INACTIVE}`
- **Access**: Public / Staff / Admin
- **Responses**:
  - `200 OK`: Array of physical room records (Room number, floor, status, propertyName, roomTypeName).

#### 2.7 Create Physical Room
- **Method**: `POST`
- **Path**: `/api/rooms`
- **Access**: Admin Role (`ROLE_ADMIN`)
- **Headers**: `Authorization: Bearer <token>`
- **Request Body**:
  ```json
  {
    "propertyId": 1,
    "roomTypeId": 1,
    "roomNumber": "102",
    "floor": 1,
    "status": "ACTIVE"
  }
  ```
- **Responses**:
  - `201 Created`: Created `RoomDto`.
  - `409 Conflict`: Room number already exists in this property.

#### 2.8 Update Room Operational Status (Staff / Maintenance Workflow)
- **Method**: `PUT` or `PATCH`
- **Path**: `/api/rooms/{id}/status`
- **Access**: Staff or Admin (`ROLE_STAFF`, `ROLE_ADMIN`)
- **Headers**: `Authorization: Bearer <token>`
- **Request Body**:
  ```json
  {
    "status": "MAINTENANCE"
  }
  ```
- **Responses**:
  - `200 OK`: Updated `RoomDto` reflecting new operational status. Rooms in `MAINTENANCE` or `INACTIVE` status are automatically excluded from customer availability calculations.
  - `404 Not Found`: Room ID not found.

---

### 3. Reservations & Availability (`booking-service`)

#### 3.1 Check Dynamic Room Availability
- **Method**: `GET`
- **Path**: `/api/availability?propertyId={id}&checkInDate={YYYY-MM-DD}&checkOutDate={YYYY-MM-DD}`
- **Access**: Public
- **Mathematical Overlap Condition Evaluated**:
  $$\text{Overlap} \iff (S_{\text{existing}} < E_{\text{requested}}) \land (E_{\text{existing}} > S_{\text{requested}})$$
  Rooms in `MAINTENANCE` or with active `CONFIRMED` or `PENDING` bookings are excluded.
- **Responses**:
  - `200 OK`:
    ```json
    [
      {
        "roomId": 1,
        "roomNumber": "101",
        "floor": 1,
        "propertyId": 1,
        "propertyName": "Starlight Ocean Resort & Spa",
        "roomTypeId": 1,
        "roomTypeName": "Deluxe Oceanfront Suite",
        "description": "Panoramic ocean view with private balcony and king bed",
        "basePricePerNight": 350.00,
        "totalNights": 5,
        "totalPrice": 1750.00,
        "capacityAdults": 2,
        "capacityChildren": 1,
        "checkInDate": "2026-10-10",
        "checkOutDate": "2026-10-15"
      }
    ]
    ```

#### 3.2 Create Reservation
- **Method**: `POST`
- **Path**: `/api/bookings`
- **Access**: Authenticated Guest / Staff / Admin
- **Headers**: `Authorization: Bearer <token>`
- **Request Body**:
  ```json
  {
    "userId": 4,
    "propertyId": 1,
    "roomTypeId": 1,
    "roomId": 1,
    "checkInDate": "2026-10-10",
    "checkOutDate": "2026-10-15",
    "guestName": "Jane Doe",
    "guestEmail": "jane@example.com",
    "guestPhone": "+1-555-0199",
    "numberOfGuests": 2
  }
  ```
- **Responses**:
  - `201 Created`: `BookingResponseDto` with unique reference code (e.g., `SL-2026-D289A66A`) and status `CONFIRMED`.
  - `400 Bad Request`: Invalid dates (check-in $\ge$ check-out, or check-in in the past).
  - `409 Conflict`: Room is already booked for overlapping dates (**Double Booking Prevention**) or in maintenance.

#### 3.3 Get User Reservations ("My Bookings")
- **Method**: `GET`
- **Path**: `/api/bookings/user/{userId}`
- **Access**: Authenticated User (Own bookings) or Admin/Staff
- **Headers**: `Authorization: Bearer <token>`
- **Responses**:
  - `200 OK`: Array of `BookingResponseDto` records.

#### 3.4 Get All Reservations (Admin / Staff Global Ledger)
- **Method**: `GET`
- **Path**: `/api/bookings`
- **Access**: Staff or Admin (`ROLE_STAFF`, `ROLE_ADMIN`)
- **Headers**: `Authorization: Bearer <token>`
- **Responses**:
  - `200 OK`: Array of all reservation records across all properties.

#### 3.5 Get Reservation by ID
- **Method**: `GET`
- **Path**: `/api/bookings/{id}`
- **Access**: Authenticated User (Own booking) or Admin/Staff
- **Responses**:
  - `200 OK`: `BookingResponseDto`.
  - `404 Not Found`: Booking ID does not exist.

#### 3.6 Cancel Reservation
- **Method**: `POST` or `PUT`
- **Path**: `/api/bookings/{id}/cancel`
- **Query Parameter / Body (Optional)**: `reason=Flight+rescheduled` or `{ "reason": "Flight rescheduled" }`
- **Access**: Authenticated Guest (Own booking) or Admin/Staff
- **Headers**: `Authorization: Bearer <token>`
- **Responses**:
  - `200 OK`: Updated `BookingResponseDto` with `status: "CANCELLED"`, `cancellationReason`, and `cancelledAt`. Performs a non-destructive state transition (retaining audit records) and immediately restores room inventory to availability searches.
  - `400 Bad Request`: Booking is already completed or already cancelled.
  - `404 Not Found`: Booking ID does not exist.
