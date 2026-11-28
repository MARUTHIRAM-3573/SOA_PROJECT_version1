# Architecture & Systems Design Documentation
## Starlight Stays & Resorts (SOA S004 / PS004)
**Target Platform**: Distributed Microservices System  
**Frameworks**: Java 21 LTS, Spring Boot 3.3, Spring Cloud 2023, Netflix Eureka, Spring Cloud Gateway, PostgreSQL  

---

### 1. High-Level Distributed Architecture

```
                                +--------------------------------------+
                                |           React 18 + Vite            |
                                |     Frontend SPA (Port 5173)         |
                                +------------------+-------------------+
                                                   |
                                                   | HTTP (All API Calls)
                                                   v
+------------------------------------------------------------------------------------------------------+
|                                    API GATEWAY (Port 8080)                                           |
|                           Spring Cloud Gateway (Reactive / Netty)                                    |
|         - Reverse Proxy Routing (/api/auth/**, /api/properties/**, /api/bookings/**)                |
|         - Global CORS Management (Allow localhost:5173)                                              |
|         - Dynamic Discovery Routing via Eureka (lb://SERVICE-NAME)                                   |
+-------------------+------------------------------+------------------------------+--------------------+
                    |                              |                              |
                    | lb://user-service            | lb://room-service            | lb://booking-service
                    v                              v                              v
+------------------------------------+ +-------------------------------+ +-------------------------------+
|            USER SERVICE            | |          ROOM SERVICE         | |        BOOKING SERVICE        |
|            (Port 8081)             | |          (Port 8082)          | |          (Port 8083)          |
|------------------------------------| |-------------------------------| |-------------------------------|
| - Authentication & JWT Signing     | | - Properties & Locations      | | - Reservation Lifecycle       |
| - BCrypt Password Hashing          | | - Room Types & Pricing        | | - Double Booking Prevention   |
| - Role RBAC (GUEST, STAFF, ADMIN)  | | - Physical Room Inventory     | | - Dynamic Room Availability   |
| - User Profiles & Staff Directory  | | - Maintenance Room States     | | - OpenFeign to Room Service   |
+-----------------+------------------+ +---------------+---------------+ +---------------+---------------+
                  |                                    |                                 |
                  | Dedicated JDBC                     | Dedicated JDBC                  | Dedicated JDBC
                  v                                    v                                 v
+------------------------------------+ +-------------------------------+ +-------------------------------+
|         PostgreSQL Database        | |      PostgreSQL Database      | |      PostgreSQL Database      |
|         (starlight_user_db)        | |      (starlight_room_db)      | |     (starlight_booking_db)    |
+------------------------------------+ +-------------------------------+ +-------------------------------+

                                                   ^
                                                   | Heartbeats & Registry Queries
+--------------------------------------------------+---------------------------------------------------+
|                                      NETFLIX EUREKA REGISTRY                                         |
|                                     discovery-server (Port 8761)                                     |
+------------------------------------------------------------------------------------------------------+
```

---

### 2. Service Ownership & Bounded Contexts

| Microservice | Port | Bounded Context | Database Ownership | Published APIs |
| :--- | :--- | :--- | :--- | :--- |
| `discovery-server` | 8761 | Infrastructure / Registry | In-memory Eureka state | `/eureka/**` dashboard & REST registry |
| `api-gateway` | 8080 | Edge Gateway / Routing | None (Stateless proxy) | Exposes unified `/api/**` to frontend |
| `user-service` | 8081 | Identity & Access (IAM) | `starlight_user_db` | `/api/auth/**`, `/api/users/**` |
| `room-service` | 8082 | Hotel Assets & Inventory | `starlight_room_db` | `/api/properties/**`, `/api/room-types/**`, `/api/rooms/**` |
| `booking-service` | 8083 | Reservations & Availability | `starlight_booking_db` | `/api/bookings/**`, `/api/availability/**` |

---

### 3. Inter-Service Communication Strategy

1. **Strict Database Encapsulation**: No service connects directly to another service's database.
2. **OpenFeign Declarative REST Client**:
   When `booking-service` needs room metadata, it uses an OpenFeign client:
   ```java
   @FeignClient(name = "room-service")
   public interface RoomServiceClient {
       @GetMapping("/api/rooms/{id}")
       RoomDto getRoomById(@PathVariable("id") Long id);

       @GetMapping("/api/rooms")
       List<RoomDto> getRoomsByProperty(@RequestParam("propertyId") Long propertyId);

       @GetMapping("/api/properties/{id}")
       PropertyDto getPropertyById(@PathVariable("id") Long id);
   }
   ```
3. **Dynamic Resolution**: Eureka resolves the service name `room-service` to active instances, preventing hardcoded hostnames or ports.

---

### 4. Double-Booking Prevention Algorithm

Double booking is mathematically defined by the intersection of two half-open intervals $[S_1, E_1)$ and $[S_2, E_2)$, where check-in is inclusive and check-out is exclusive:
$$\text{Overlap} \iff (S_1 < E_2) \land (E_1 > S_2)$$

#### Spring Data JPA Implementation
```java
@Query("SELECT b FROM Booking b WHERE b.roomId = :roomId " +
       "AND b.status IN ('CONFIRMED', 'PENDING') " +
       "AND b.checkInDate < :checkOutDate " +
       "AND b.checkOutDate > :checkInDate")
List<Booking> findConflictingBookings(@Param("roomId") Long roomId,
                                     @Param("checkInDate") LocalDate checkInDate,
                                     @Param("checkOutDate") LocalDate checkOutDate);
```

If `findConflictingBookings(...)` returns any record, the service throws `BookingConflictException`, which the centralized `GlobalExceptionHandler` maps to **HTTP 409 Conflict**.

---

### 5. Dynamic Availability Calculation

Rather than maintaining a stale boolean flag, availability is calculated dynamically on-demand:
1. `booking-service` calls `room-service` to retrieve all rooms for the requested property with status `ACTIVE`.
2. It queries `starlight_booking_db` for active reservations overlapping with the requested date interval.
3. Booked rooms are subtracted from active inventory:
   $$\text{Available Rooms} = \text{Active Physical Rooms} \setminus \text{Overlapping Booked Rooms}$$
4. For each available room, nightly rate and total price for the span are computed and returned to the client.
5. When a booking is cancelled (`CONFIRMED -> CANCELLED`), it is immediately omitted from future conflict checks, restoring room availability in real-time.
