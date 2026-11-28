# 05 - Database Architecture & Schema Isolation
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. Database-per-Service Principle
In accordance with microservice design principles, the platform enforces absolute database isolation. There are three separate PostgreSQL databases managed by dedicated Spring Data JPA configurations:

```
+---------------------+     +---------------------+     +---------------------+
|  starlight_user_db  |     |  starlight_room_db  |     | starlight_booking_db|
|  (User Service)     |     |  (Room Service)     |     | (Booking Service)   |
|  Port: 5432         |     |  Port: 5432         |     | Port: 5432          |
+---------------------+     +---------------------+     +---------------------+
| tables:             |     | tables:             |     | tables:             |
|  - users            |     |  - properties       |     |  - bookings         |
|                     |     |  - room_types       |     |                     |
|                     |     |  - rooms            |     |                     |
+---------------------+     +---------------------+     +---------------------+
```

---

### 2. Detailed Schema Definitions

#### 2.1 `starlight_user_db`

##### Table: `users`
| Column Name | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Unique identifier for user |
| `username` | `VARCHAR(60)` | `NOT NULL, UNIQUE` | Unique login username |
| `email` | `VARCHAR(120)` | `NOT NULL, UNIQUE` | Unique email address |
| `password` | `VARCHAR(255)` | `NOT NULL` | BCrypt-hashed password string |
| `full_name` | `VARCHAR(100)` | `NOT NULL` | Full legal name of user |
| `phone` | `VARCHAR(20)` | `NULLABLE` | Contact phone number |
| `role` | `VARCHAR(20)` | `NOT NULL` | Enum: `GUEST`, `STAFF`, `ADMIN` |
| `created_at` | `TIMESTAMP` | `NOT NULL, UP-FALSE` | Record creation timestamp |

---

#### 2.2 `starlight_room_db`

##### Table: `properties`
| Column Name | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Unique property identifier |
| `name` | `VARCHAR(100)` | `NOT NULL` | Property display name |
| `code` | `VARCHAR(30)` | `NOT NULL, UNIQUE` | Unique uppercase identifier (e.g. `SL-OCEAN`) |
| `description` | `TEXT` | `NULLABLE` | Comprehensive overview & amenities |
| `address` | `VARCHAR(200)` | `NOT NULL` | Street address |
| `city` | `VARCHAR(60)` | `NOT NULL` | City name |
| `state` | `VARCHAR(60)` | `NULLABLE` | State or province |
| `country` | `VARCHAR(60)` | `NOT NULL` | Sovereign country |
| `contact_email`| `VARCHAR(120)`| `NULLABLE` | Front-desk email |
| `contact_phone`| `VARCHAR(20)` | `NULLABLE` | Front-desk phone |
| `active` | `BOOLEAN` | `NOT NULL, DEFAULT TRUE` | Visibility flag |
| `created_at` | `TIMESTAMP` | `NOT NULL, UP-FALSE` | Timestamp of onboarding |

##### Table: `room_types`
| Column Name | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Unique room category identifier |
| `property_id` | `BIGINT` | `NOT NULL, FK` | Foreign key referencing `properties(id)` |
| `name` | `VARCHAR(80)` | `NOT NULL` | Category name (e.g. "Deluxe Oceanfront Suite") |
| `code` | `VARCHAR(30)` | `NOT NULL` | Category short code |
| `description` | `TEXT` | `NULLABLE` | Room amenities & layout description |
| `base_price` | `NUMERIC(10,2)`| `NOT NULL` | Base price per night |
| `capacity_adults`| `INTEGER` | `NOT NULL, DEFAULT 2`| Maximum adult capacity |
| `capacity_children`|`INTEGER`| `NOT NULL, DEFAULT 1`| Maximum child capacity |
| `active` | `BOOLEAN` | `NOT NULL, DEFAULT TRUE` | Operational availability |

##### Table: `rooms`
| Column Name | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Physical room identifier |
| `property_id` | `BIGINT` | `NOT NULL, FK` | Foreign key referencing `properties(id)` |
| `room_type_id`| `BIGINT` | `NOT NULL, FK` | Foreign key referencing `room_types(id)` |
| `room_number` | `VARCHAR(20)` | `NOT NULL` | Physical door room number (e.g. `101`) |
| `floor` | `INTEGER` | `NOT NULL, DEFAULT 1`| Building floor number |
| `status` | `VARCHAR(20)` | `NOT NULL` | Enum: `ACTIVE`, `MAINTENANCE`, `INACTIVE` |
| `created_at` | `TIMESTAMP` | `NOT NULL, UP-FALSE` | Record creation timestamp |

*Unique Composite Constraint*: `(property_id, room_number)` ensures unique room numbers per property.

---

#### 2.3 `starlight_booking_db`

##### Table: `bookings`
| Column Name | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Unique booking identifier |
| `booking_reference`| `VARCHAR(30)`| `NOT NULL, UNIQUE`| Public reference code (e.g., `SL-2026-BD290963`) |
| `user_id` | `BIGINT` | `NOT NULL` | Logical reference to user in `starlight_user_db` |
| `property_id` | `BIGINT` | `NOT NULL` | Logical reference to property in `starlight_room_db` |
| `room_type_id`| `BIGINT` | `NOT NULL` | Logical reference to room type in `starlight_room_db` |
| `room_id` | `BIGINT` | `NOT NULL` | Logical reference to physical room in `starlight_room_db` |
| `check_in_date`| `DATE` | `NOT NULL` | Check-in arrival date (inclusive) |
| `check_out_date`|`DATE` | `NOT NULL` | Check-out departure date (exclusive) |
| `status` | `VARCHAR(20)` | `NOT NULL` | Enum: `PENDING`, `CONFIRMED`, `CANCELLED`, `COMPLETED` |
| `total_price` | `NUMERIC(10,2)`| `NOT NULL` | Calculated total cost ($N \times \text{basePrice}$) |
| `guest_name` | `VARCHAR(100)`| `NOT NULL` | Primary registered guest name |
| `guest_email` | `VARCHAR(120)`| `NOT NULL` | Guest notification email |
| `guest_phone` | `VARCHAR(20)` | `NULLABLE` | Guest emergency telephone |
| `number_of_guests`|`INTEGER` | `NOT NULL, DEFAULT 1`| Total occupants |
| `cancellation_reason`|`VARCHAR(255)`| `NULLABLE` | Customer or staff reason for cancellation |
| `cancelled_at`| `TIMESTAMP` | `NULLABLE` | Audit timestamp when cancellation occurred |
| `created_at` | `TIMESTAMP` | `NOT NULL, UP-FALSE` | Reservation timestamp |
| `updated_at` | `TIMESTAMP` | `NULLABLE` | Last modification timestamp |

---

### 3. Data Integrity & Foreign Key Design Choices
Notice that `starlight_booking_db.bookings` contains `user_id`, `property_id`, and `room_id` as raw `BIGINT` values without physical database foreign key constraints. 
This is an intentional, textbook microservice pattern:
- Enforcing physical database foreign keys across databases is impossible without distributed locks and monolithic database coupling.
- Consistency is maintained at the service application layer via REST validation (`RoomServiceClient`) before booking confirmation.
