# 01 - Problem Statement & Domain Context
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. Executive Summary & Industry Context
Traditional hospitality reservation platforms are frequently built upon monolithic application architectures and tightly-coupled shared databases. In multi-property hotel chains, this monolithic structure precipitates severe operational and technical bottlenecks:

1. **Double-Booking Vulnerabilities**: Concurrent booking requests under high traffic often experience race conditions when accessing shared inventory tables, resulting in customer dissatisfaction, costly re-accommodations, and brand erosion.
2. **Cascading Service Failures**: A performance bottleneck or outage in one subsystem (e.g., end-of-month reporting, analytics, or user registration spikes) degrades or crashes the core booking engine.
3. **Operational Rigidity**: Deploying bug fixes, rate adjustments, or new property onboarding requires rebuilding and redeploying the entire monolithic enterprise application.
4. **Lack of Dynamic Operational Status**: Rooms undergoing urgent maintenance, deep cleaning, or structural inspection are often locked out clumsily or mistakenly left open to reservation, causing operational friction for front-desk and housekeeping staff.

---

### 2. Business Profile: Starlight Stays & Resorts
**Starlight Stays & Resorts** operates a luxury portfolio of geographically dispersed hospitality properties across premier destinations:
- **Starlight Ocean Resort & Spa** (Maui, Hawaii) — Beachfront luxury retreat with private cabanas and oceanfront suites.
- **Starlight Alpine Mountain Lodge** (Aspen, Colorado) — High-altitude ski sanctuary with heated infinity pools and ski-in/ski-out access.
- **Starlight Lake Tahoe Lodge** (South Lake Tahoe, California) — Alpine lakefront sanctuary with private boat dock and forest views.
- **Starlight Grand Canyon Retreat** (Grand Canyon, Arizona) — Rim-side luxury chalets offering private stargazing terraces.

Each property operates unique room types (e.g., *Deluxe Oceanfront Suite*, *Alpine Chalet*, *Executive Penthouse*), dynamic seasonal pricing, and physical room numbers on different floors.

---

### 3. The Core Engineering Challenge
To resolve these systemic deficiencies, Starlight Stays & Resorts commissioned the development of an enterprise-grade, **Service-Oriented Architecture (SOA)** and **Distributed Microservices Platform**. 

The system mandates:
- **Decoupled Autonomous Microservices**: Clear domain boundaries establishing dedicated services for Identity (`user-service`), Property & Room Inventory (`room-service`), and Reservations (`booking-service`).
- **Database-per-Service Isolation**: Each service owns its dedicated PostgreSQL database schema (`starlight_user_db`, `starlight_room_db`, `starlight_booking_db`). Cross-service database queries and shared foreign keys are strictly prohibited.
- **Single Entry Point**: An intelligent Spring Cloud API Gateway (`:8080`) routing all client requests dynamically using Netflix Eureka service discovery (`:8761`).
- **Mathematical Double-Booking Prevention**: Half-open date interval collision detection ($[S, E)$) enforced at the persistence transaction boundary, returning HTTP 409 Conflict upon overlapping attempts.
- **Zero-Trust Role-Based Access Control**: Stateless JWT bearer token authentication enforcing strict privilege separation between `GUEST`, `STAFF`, and `ADMIN`.
