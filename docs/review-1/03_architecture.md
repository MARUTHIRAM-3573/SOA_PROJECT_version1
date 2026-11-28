# 03 - System Architecture & Top-Level Design
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. High-Level Architecture Overview
The Starlight Stays & Resorts platform adheres to modern **Service-Oriented Architecture (SOA)** and **Microservices Design Patterns**. All ingress traffic originates from modern client devices (Vite + React Single-Page Application) and converges upon a high-performance **Spring Cloud API Gateway** (`:8080`). The API Gateway relies on **Netflix Eureka** (`:8761`) to dynamically resolve backend microservice instances, ensuring seamless load balancing and fault tolerance.

```
                   +-----------------------------------------------+
                   |           React Single Page Application       |
                   |               (Vite + CSS Modules)            |
                   +-----------------------+-----------------------+
                                           | HTTP Requests (REST)
                                           v
                   +-----------------------------------------------+
                   |           Spring Cloud API Gateway            |
                   |                  Port: 8080                   |
                   |      CORS Filter / Path Predicates / LoadBal  |
                   +-----------------------+-----------------------+
                                           |
         +---------------------------------+---------------------------------+
         |                                 |                                 |
         v                                 v                                 v
+------------------+             +------------------+             +------------------+
|   User Service   |             |   Room Service   |             | Booking Service  |
|    Port: 8081    |             |    Port: 8082    |             |    Port: 8083    |
| Auth / RBAC / JWT|             | Properties/Rooms |             | Res/Availability |
+--------+---------+             +--------+---------+             +--------+---------+
         |                                |                                |
         | JDBC                           | JDBC                           | Feign Client
         v                                v                                +-------> (To Room Service)
+------------------+             +------------------+             +--------v---------+
| PostgreSQL       |             | PostgreSQL       |             | PostgreSQL       |
| starlight_user_db|             | starlight_room_db|             | starlight_booking|
+------------------+             +------------------+             +------------------+
         ^                                ^                                ^
         |                                |                                |
         +--------------------------------+--------------------------------+
                                          | Heartbeat / Service Discovery
                                          v
                               +--------------------+
                               |   Eureka Server    |
                               |     Port: 8761     |
                               +--------------------+
```

---

### 2. Microservice Decomposition & Port Allocation

| Component Name | Service Name in Eureka | Port | Technology Stack | Primary Responsibility |
|---|---|---|---|---|
| **Eureka Discovery Server** | `DISCOVERY-SERVER` | `8761` | Spring Cloud Netflix Eureka | Service registration registry, heartbeat monitoring, topology distribution. |
| **API Gateway** | `API-GATEWAY` | `8080` | Spring Cloud Gateway (Netty) | Single public entry point, CORS configuration, path routing via `lb://`. |
| **User Service** | `USER-SERVICE` | `8081` | Spring Boot 3.3.4, Spring Security | User registration, login, BCrypt password hashing, JWT minting and validation. |
| **Room Service** | `ROOM-SERVICE` | `8082` | Spring Boot 3.3.4, Spring Data JPA | Multi-property management, room type catalogs, physical room inventory & maintenance. |
| **Booking Service** | `BOOKING-SERVICE` | `8083` | Spring Boot 3.3.4, Spring Cloud OpenFeign | Availability calculation, double-booking prevention, reservation lifecycle, cancellation. |
| **Frontend Application** | Client UI | `5173` | React 19, Vite, Vanilla CSS | Guest booking portal, My Bookings ledger, Staff room management, Admin dashboard. |

---

### 3. Key SOA Architectural Principles Enforced

#### 3.1 Database-per-Service Pattern
Each domain service connects exclusively to its isolated PostgreSQL database schema.
- Under no circumstances does `booking-service` query `starlight_room_db` directly via SQL.
- When `booking-service` requires room or property details to calculate availability or confirm reservations, it executes declarative REST calls via **Spring Cloud OpenFeign** over the internal service mesh (`lb://room-service`).

#### 3.2 Service Autonomy & Independent Deployability
Every service constitutes a standalone Maven project with its own `pom.xml`, dependency tree, and executable `.jar`. Services can be upgraded, scaled horizontally, or restarted independently without interrupting neighboring services.

#### 3.3 Client-Side Load Balancing
Services communicate using symbolic service identifiers (e.g., `room-service`, `booking-service`) registered with Eureka. The Spring Cloud LoadBalancer client resolves the target IP and port at runtime, eliminating hardcoded hostnames.
