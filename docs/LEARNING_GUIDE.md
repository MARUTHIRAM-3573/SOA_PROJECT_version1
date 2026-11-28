# Starlight Stays & Resorts — SOA & Microservices Learning Guide
## Academic Viva Voce Preparation & Conceptual Architecture Reference
**Project**: S004 / PS004 — Multi-Property Hospitality Reservation & Management System  
**Organization**: Starlight Stays & Resorts  
**Stack**: Java 21 LTS | Spring Boot 3.3 | Spring Cloud 2023 | Netflix Eureka | Spring Cloud Gateway | PostgreSQL | React + Vite  

---

### Table of Contents
1. [Service-Oriented Architecture (SOA)](#1-what-is-soa)
2. [Microservices Architecture](#2-what-are-microservices)
3. [Rationale for Microservices in Hospitality](#3-why-did-we-use-microservices)
4. [Netflix Eureka](#4-what-is-eureka)
5. [Service Discovery Mechanism](#5-what-is-service-discovery)
6. [API Gateway Pattern](#6-what-is-api-gateway)
7. [JSON Web Tokens (JWT)](#7-what-is-jwt)
8. [Authentication vs Authorization](#8-authentication-vs-authorization)
9. [Inter-Service Communication (OpenFeign)](#9-what-is-inter-service-communication)
10. [Database-per-Service & Bounded Contexts](#10-why-separate-database-ownership)
11. [Dynamic Availability Calculation](#11-how-does-availability-work)
12. [Double-Booking Prevention Algorithm](#12-how-does-double-booking-prevention-work)
13. [Reservation Cancellation & Inventory Restoration](#13-how-does-cancellation-affect-availability)
14. [Decoupled Frontend-Backend Architecture](#14-why-is-the-frontend-separated-from-backend)
15. [End-to-End Request Flow Walkthrough](#15-how-does-the-complete-request-flow-work)

---

### 1. What is SOA?

#### WHAT
**Service-Oriented Architecture (SOA)** is an architectural paradigm where software applications are designed as a collection of independent, loosely coupled, and interoperable business services. Each service embodies a complete business capability and communicates using standard protocols (such as HTTP/REST or messaging).

#### WHY
Traditional monolithic architectures bundle presentation, domain logic, and persistence into a single codebase. As systems grow, monoliths become difficult to scale, test, deploy, and maintain. SOA breaks large systems into cohesive functional units that can evolve independently.

#### HOW IT WORKS IN OUR PROJECT
In Starlight Stays & Resorts, the hospitality business is broken down into distinct services:
- **User Management & Security Service** (`user-service`)
- **Property & Room Inventory Service** (`room-service`)
- **Reservation & Booking Service** (`booking-service`)
- **Infrastructure Services** (`discovery-server` and `api-gateway`)

#### VIVA QUESTION
> **Examiner**: *What is the primary difference between traditional SOA and modern Microservices?*  
> **Student Answer**: Traditional SOA historically relied on centralized Enterprise Service Buses (ESBs) with heavyweight protocols (SOAP/XML) and shared databases. Modern Microservices refine SOA principles using lightweight REST APIs (JSON), independent database ownership per service ("smart endpoints and dumb pipes"), and decentralized deployment.

---

### 2. What are Microservices?

#### WHAT
**Microservices** are an architectural style that structures an application as a suite of small, autonomous services modeled around distinct business domains. Each microservice runs in its own process, owns its own data, and can be developed, deployed, and scaled independently.

#### WHY
- **Fault Isolation**: A failure in the room review or analytics logic does not crash user login or active bookings.
- **Independent Scalability**: During seasonal flash sales, `booking-service` can be scaled out to 10 instances while `room-service` remains on 2 instances.
- **Technology Flexibility**: Different services can use different tools or database optimizations best suited for their domain.

#### HOW IT WORKS IN OUR PROJECT
We maintain 5 distinct Spring Boot processes:
1. `discovery-server` (Port 8761)
2. `api-gateway` (Port 8080)
3. `user-service` (Port 8081)
4. `room-service` (Port 8082)
5. `booking-service` (Port 8083)

#### VIVA QUESTION
> **Examiner**: *Can a microservice directly write to another microservice's database?*  
> **Student Answer**: Absolutely not. Direct cross-database access violates the microservice encapsulation principle. If `booking-service` needs room data, it must query `room-service` through its published REST API via OpenFeign, never by joining `room-service` database tables.

---

### 3. Why did we use Microservices?

#### WHAT
The choice of microservices for Starlight Stays & Resorts addresses the high-concurrency, multi-property hospitality business model.

#### WHY
Hospitality platforms experience highly asymmetric workloads:
1. **Search & Availability Queries** occur at 100x the volume of confirmed reservations.
2. **Promotional Peaks** create burst traffic for specific destinations.
3. Decoupling ensures that high query volumes do not degrade database write performance during booking checkout.

#### HOW IT WORKS IN OUR PROJECT
- Property managers updating room prices or maintenance states work through `room-service` without contending locks against guests booking dates in `booking-service`.
- Dynamic availability checks compute free room inventories without blocking User authentication.

#### VIVA QUESTION
> **Examiner**: *What are the tradeoffs or disadvantages of choosing microservices over a monolith?*  
> **Student Answer**: Microservices introduce distributed systems complexity: network latency between services, distributed transaction management (eventual consistency), service discovery overhead, more complex observability/debugging, and deployment orchestration requirements.

---

### 4. What is Eureka?

#### WHAT
**Netflix Eureka** is a REST-based Service Registry and Discovery server used in Spring Cloud ecosystems. It serves as a phonebook for distributed microservices.

#### WHY
In distributed environments and cloud deployments, IP addresses and ports of microservice instances are dynamic (due to auto-scaling, container restarts, or DHCP assignment). Hardcoding URLs (`http://192.168.1.50:8082`) in code is fragile and breaks scalability.

#### HOW IT WORKS IN OUR PROJECT
- `discovery-server` runs on port `8761` using `@EnableEurekaServer`.
- Every service (`api-gateway`, `user-service`, `room-service`, `booking-service`) includes `spring-cloud-starter-netflix-eureka-client` and registers itself with an application name upon startup.
- Services send heartbeats every 30 seconds to maintain an active lease in the registry.

#### VIVA QUESTION
> **Examiner**: *What happens if a registered microservice crashes unexpectedly in Eureka?*  
> **Student Answer**: If Eureka does not receive heartbeats from a service within its renewal threshold (typically 90 seconds), the instance lease expires and Eureka removes it from the routing table. Eureka also enters "Self-Preservation Mode" if a sudden large percentage of heartbeats drop, preventing premature mass-deregistration during temporary network partitions.

---

### 5. What is Service Discovery?

#### WHAT
**Service Discovery** is the automated mechanism by which microservices dynamically discover the network locations (IP address and port) of other collaborating services.

#### WHY
It enables client-side load balancing, seamless failover, and dynamic horizontal scaling without manual configuration changes or static DNS updates.

#### HOW IT WORKS IN OUR PROJECT
When `booking-service` needs room details to validate a reservation, its `@FeignClient(name = "room-service")` asks the local Eureka cache for healthy instances of `ROOM-SERVICE`. Eureka resolves this to `localhost:8082`, and Spring Cloud LoadBalancer dispatches the request.

#### VIVA QUESTION
> **Examiner**: *What is the difference between client-side and server-side service discovery?*  
> **Student Answer**: In client-side discovery (like Netflix Eureka + Spring Cloud LoadBalancer), the client queries the service registry directly and selects an instance to call. In server-side discovery (like AWS ALB or Kubernetes Services), the client calls a central proxy/router which queries the registry and forwards traffic.

---

### 6. What is API Gateway?

#### WHAT
The **API Gateway** is a single entry-point reverse proxy that sits between external clients (e.g., React frontend, mobile apps) and internal microservices.

#### WHY
- Shields internal microservice topology and ports from public exposure.
- Eliminates Cross-Origin Resource Sharing (CORS) friction by serving all endpoints under one domain/port.
- Centralizes cross-cutting concerns: request routing, rate limiting, token forwarding, SSL termination, and security validation.

#### HOW IT WORKS IN OUR PROJECT
- `api-gateway` runs on port `8080` using Spring Cloud Gateway (reactive Netty runtime).
- It defines declarative routes in `application.yml`:
  - `/api/auth/**` and `/api/users/**` $\rightarrow$ `lb://user-service`
  - `/api/properties/**`, `/api/room-types/**`, `/api/rooms/**` $\rightarrow$ `lb://room-service`
  - `/api/bookings/**` and `/api/availability/**` $\rightarrow$ `lb://booking-service`
- Frontend only ever connects to `http://localhost:8080`.

#### VIVA QUESTION
> **Examiner**: *Why does Spring Cloud Gateway use Netty instead of standard Tomcat?*  
> **Student Answer**: Spring Cloud Gateway is built on Spring WebFlux and Project Reactor. It uses an asynchronous, non-blocking event-loop architecture powered by Netty, allowing it to handle thousands of concurrent connections with minimal memory and thread overhead compared to thread-per-request servlet containers like Tomcat.

---

### 7. What is JWT?

#### WHAT
A **JSON Web Token (JWT)** is an open standard (RFC 7519) for securely transmitting information between parties as a compact, URL-safe JSON object cryptographically signed using a secret key (HMAC SHA-512) or public/private key pair (RSA).

#### WHY
In stateless microservice architectures, session storage in server memory (like `HttpSession`) does not scale because requests from the same user may hit different microservice instances. JWT enables stateless authentication where the token itself holds the verifiable user identity.

#### HOW IT WORKS IN OUR PROJECT
- When a user logs in via `/api/auth/login`, `user-service` verifies credentials using BCrypt and generates a signed JWT.
- **Header**: Algorithm (`HS512`) and Token Type (`JWT`).
- **Payload Claims**: User ID (`userId`), Username (`sub`), Role (`role`), Issue Time (`iat`), Expiration (`exp`).
- **Signature**: `HMACSHA512(base64UrlEncode(header) + "." + base64UrlEncode(payload), secretKey)`.
- React stores the JWT in `localStorage` and sends it as `Authorization: Bearer <token>` on protected calls.

#### VIVA QUESTION
> **Examiner**: *Can a client modify the claims (like changing role from GUEST to ADMIN) inside a JWT?*  
> **Student Answer**: A client can decode and view the Base64 payload, but any tampering with the claims invalidates the cryptographic signature. The server verifies the signature with its private secret key; if a single character is altered, validation fails and returns HTTP 401/403.

---

### 8. Authentication vs Authorization

#### WHAT
- **Authentication**: Verifies *who* the user is (Identity).
- **Authorization**: Verifies *what* the user has permission to do (Privilege/Access Control).

#### WHY
Knowing that a user is registered (authenticated) does not entitle them to delete properties, modify other guests' bookings, or update room maintenance statuses (authorized actions).

#### HOW IT WORKS IN OUR PROJECT
- **Authentication**: `AuthService` verifies username and password, then issues a signed JWT.
- **Authorization**: `JwtAuthenticationFilter` and Spring Security evaluate `@PreAuthorize("hasRole('ADMIN')")`:
  - `GUEST`: Can view properties, check availability, book rooms, and view/cancel their own bookings.
  - `STAFF`: Can view all bookings, update room statuses (`ACTIVE`, `MAINTENANCE`).
  - `ADMIN`: Full permissions including creating new properties, room types, and rooms.

#### VIVA QUESTION
> **Examiner**: *How does Spring Security know the user's role from the JWT?*  
> **Student Answer**: The `JwtAuthenticationFilter` intercepts the request, validates the token using `JwtService`, extracts the `role` claim, converts it into a `SimpleGrantedAuthority("ROLE_" + role)`, and populates Spring's `SecurityContextHolder`.

---

### 9. What is Inter-Service Communication?

#### WHAT
**Inter-Service Communication** is the mechanism allowing one microservice to invoke functionality or retrieve data from another microservice over the network.

#### WHY
Microservices are strictly decoupled, but business transactions often require cross-domain collaboration. For example, creating a reservation requires verifying that the physical room actually exists in the property inventory.

#### HOW IT WORKS IN OUR PROJECT
- We use **Spring Cloud OpenFeign**, a declarative HTTP client.
- `booking-service` defines:
  ```java
  @FeignClient(name = "room-service")
  public interface RoomServiceClient {
      @GetMapping("/api/rooms/{id}")
      RoomDto getRoomById(@PathVariable("id") Long id);
      
      @GetMapping("/api/properties/{id}")
      PropertyDto getPropertyById(@PathVariable("id") Long id);
  }
  ```
- OpenFeign uses Eureka to resolve the service name `room-service`, makes an HTTP GET call, and deserializes the JSON response into DTOs.

#### VIVA QUESTION
> **Examiner**: *What happens if `room-service` is down when `booking-service` tries to call it?*  
> **Student Answer**: The OpenFeign client throws a `FeignException` (or `RetryableException`). In our architecture, the `GlobalExceptionHandler` intercepts this and returns a clean HTTP 503 Service Unavailable or HTTP 500 error response without crashing the application or exposing stack traces.

---

### 10. Why Separate Database Ownership?

#### WHAT
The **Database-per-Service** pattern dictates that each microservice exclusively owns its private database. No other service may directly connect to, read from, or write to that database.

#### WHY
- **Schema Autonomy**: `room-service` can alter table columns, add indexes, or refactor schemas without risking runtime breakage in `booking-service`.
- **Loose Coupling**: Services communicate via well-defined REST contracts (APIs), not database table layouts.
- **Security & Data Governance**: Restricts blast radius in case of compromised credentials.

#### HOW IT WORKS IN OUR PROJECT
We maintain 3 dedicated PostgreSQL databases:
1. `starlight_user_db` (owned by `user-service`)
2. `starlight_room_db` (owned by `room-service`)
3. `starlight_booking_db` (owned by `booking-service`)

#### VIVA QUESTION
> **Examiner**: *If you cannot join tables across databases, how do you display a booking with its room number and resort name?*  
> **Student Answer**: We use **API Composition**. `booking-service` stores the logical foreign keys (`propertyId`, `roomId`). When a booking response DTO is constructed, it fetches the room and property details from `room-service` via OpenFeign and enriches the response payload.

---

### 11. How does Availability Work?

#### WHAT
**Dynamic Availability** is the algorithmic determination of which physical rooms can be booked for a requested check-in and check-out date range.

#### WHY
A naive boolean flag (`is_available = true/false`) cannot handle date ranges. A room is not simply "available"; it is available for *specific dates* and booked for *other dates*.

#### HOW IT WORKS IN OUR PROJECT
1. Client requests `GET /api/availability?propertyId=1&checkInDate=2026-10-10&checkOutDate=2026-10-15`.
2. `booking-service` fetches all `ACTIVE` rooms belonging to Property 1 from `room-service`.
3. `booking-service` queries its own database for all active bookings (`CONFIRMED` or `PENDING`) overlapping with `[2026-10-10, 2026-10-15)`.
4. It computes:  
   $$\text{Available Rooms} = \text{Total Active Rooms} - \text{Booked Rooms in Window}$$
5. It calculates `totalNights` and `totalPrice` for each available room and returns them to the frontend.

#### VIVA QUESTION
> **Examiner**: *How does date convention affect availability calculation?*  
> **Student Answer**: We use the standard hospitality industry convention: **Check-in is inclusive, check-out is exclusive**. A guest checking out on Oct 15 vacates the room in the morning, meaning another guest checking in on Oct 15 can book the room without overlap.

---

### 12. How does Double-Booking Prevention Work?

#### WHAT
The **Double-Booking Prevention Algorithm** enforces that a single physical room cannot have two active reservations with overlapping occupied nights.

#### WHY
Double-booking is a catastrophic failure mode in hospitality that damages guest trust, breaches contracts, and causes financial penalties.

#### HOW IT WORKS IN OUR PROJECT
Two date intervals $[S_1, E_1)$ and $[S_2, E_2)$ overlap if and only if:
$$\text{Existing Check-In} < \text{Requested Check-Out} \quad \text{AND} \quad \text{Existing Check-Out} > \text{Requested Check-In}$$

Our Spring Data JPA repository executes:
```sql
SELECT b FROM Booking b 
WHERE b.roomId = :roomId 
  AND b.status IN ('CONFIRMED', 'PENDING')
  AND b.checkInDate < :checkOutDate 
  AND b.checkOutDate > :checkInDate
```
If this query returns any records, the server immediately halts booking creation and returns **HTTP 409 Conflict** with:
`"Room is already booked for the selected dates."`

#### VIVA QUESTION
> **Examiner**: *How does your system handle two users clicking 'Book Now' at the exact same millisecond for the same room?*  
> **Student Answer**: We handle concurrent double booking through a two-layered defense: First, application-level `@Transactional` isolation checks the overlap query right before persisting. Second, PostgreSQL supports table locking / unique constraint indexing or serializable isolation so that the second transaction fails with a constraint violation and returns HTTP 409 Conflict.

---

### 13. How does Cancellation Affect Availability?

#### WHAT
The **Reservation Cancellation Workflow** updates an existing booking's lifecycle state from `CONFIRMED` to `CANCELLED` and immediately releases that room's inventory back into the available pool.

#### WHY
Rooms must never be permanently lost when a reservation is cancelled, nor should cancelled bookings be physically deleted (soft deletion preserves financial and audit history).

#### HOW IT WORKS IN OUR PROJECT
1. Client issues `POST /api/bookings/{id}/cancel`.
2. `booking-service` verifies the booking exists and updates `status = BookingStatus.CANCELLED`.
3. Because the availability query filters strictly on `status IN ('CONFIRMED', 'PENDING')`, the cancelled booking is immediately ignored in future overlap checks.
4. Next time any user queries `/api/availability`, the room shows up as available in real-time.

#### VIVA QUESTION
> **Examiner**: *Why didn't you use `repository.delete(booking)` upon cancellation?*  
> **Student Answer**: In enterprise systems, physical deletion destroys audit trails, dispute records, and analytics history. Soft state transition (`CONFIRMED -> CANCELLED`) maintains complete booking history while achieving the exact same inventory release.

---

### 14. Why is the Frontend Separated from Backend?

#### WHAT
**Decoupled Frontend-Backend Architecture** means the React user interface is built, packaged, and deployed as an independent single-page application (SPA), completely isolated from the Java Spring Boot microservices.

#### WHY
- **Separation of Concerns**: UI engineers focus on user experience, responsive design, and state management without touching Java build tools or backend logic.
- **Independent Life-Cycles**: UI tweaks or mobile app releases can be deployed continuously without rebuilding or restarting backend microservices.
- **Multi-Client Support**: The same backend API Gateway can serve web, iOS, Android, and third-party travel aggregators (e.g., Expedia).

#### HOW IT WORKS IN OUR PROJECT
- `frontend/` contains a modern React 18 + Vite project.
- It contains **zero** Spring Boot code or JAR dependencies.
- It interacts exclusively with the backend via `fetch` HTTP requests dispatched to `http://localhost:8080` (API Gateway) using `VITE_API_GATEWAY_URL`.

#### VIVA QUESTION
> **Examiner**: *Why can't the React frontend call `http://localhost:8082` (Room Service) directly?*  
> **Student Answer**: Bypassing the API Gateway violates microservice security boundaries, exposes internal network topology, requires opening CORS across every microservice port, and prevents centralized token inspection and routing.

---

### 15. How does the Complete Request Flow Work?

#### END-TO-END RESERVATION WORKFLOW
```
[User Browser]
      │
      │ 1. POST /api/auth/login { "usernameOrEmail": "guest", "password": "..." }
      ▼
[API Gateway :8080]
      │ (Matches Route /api/auth/** -> lb://user-service)
      ▼
[User Service :8081]
      │ (Validates BCrypt hash, creates JWT token)
      ▲
[User Browser] (Stores JWT in localStorage)
      │
      │ 2. GET /api/availability?propertyId=1&checkInDate=...&checkOutDate=...
      ▼
[API Gateway :8080]
      │ (Matches Route /api/availability/** -> lb://booking-service)
      ▼
[Booking Service :8083]
      │
      │ 3. FeignClient -> GET /api/rooms?propertyId=1
      ▼
[Room Service :8082] (Returns physical room inventory)
      │
      ▼
[Booking Service :8083] (Excludes rooms with active overlapping bookings)
      ▲
[User Browser] (Renders available rooms)
      │
      │ 4. POST /api/bookings (Header: Authorization: Bearer <JWT>)
      ▼
[API Gateway :8080]
      │ (Matches Route /api/bookings/** -> lb://booking-service)
      ▼
[Booking Service :8083]
      │ (Validates JWT claims, executes overlap query)
      │ (If clean -> Saves Booking with status = CONFIRMED)
      ▲
[User Browser] (Displays Booking Confirmation with Reference SL-2026-XXXX)
```

---
*Starlight Stays & Resorts — University SOA Architecture Project (S004 / PS004)*
