# Starlight Stays & Resorts
## Multi-Property Hospitality Reservation & Management System
**Project Code**: S004 / PS004  
**Architecture**: Service-Oriented Architecture (SOA) / Distributed Microservices  
**Stack**: Java 21 LTS | Spring Boot 3.3 | Spring Cloud 2023 | Netflix Eureka | Spring Cloud Gateway | PostgreSQL | React 18 + Vite  
**Status**: All Phases 1–8 Fully Implemented & Live-Verified  

---

## 1. Executive Summary

**Starlight Stays & Resorts** is an enterprise-grade, distributed hospitality management and reservation platform designed to handle multi-property resort operations across diverse geographic destinations. The system enforces strict separation between the React single-page frontend and the backend microservices, routing all client communication through a high-performance Spring Cloud API Gateway backed by Netflix Eureka service discovery.

Key capabilities include:
- Multi-property resort cataloging (e.g., Maui Ocean Resort, Aspen Mountain Lodge).
- Physical room inventory management with state transitions (`ACTIVE`, `MAINTENANCE`, `INACTIVE`).
- Real-time dynamic room availability calculation based on physical inventory minus active bookings.
- Robust, database-enforced **Double-Booking Prevention** algorithm returning HTTP 409 on date overlaps.
- Complete booking lifecycle (`PENDING` $\rightarrow$ `CONFIRMED` $\rightarrow$ `CANCELLED` $\rightarrow$ `COMPLETED`).
- Immediate inventory restoration upon booking cancellation (soft deletion).
- Stateless JWT authentication and Role-Based Access Control (`GUEST`, `STAFF`, `ADMIN`).
- Inter-service communication via Spring Cloud OpenFeign without shared databases.

---

## 2. High-Level Distributed Architecture

```
                                  +-----------------------+
                                  |     React + Vite      |
                                  |   (Frontend Client)   |
                                  |      (Port 5173)      |
                                  +-----------+-----------+
                                              |
                                              | HTTP / JSON (Port 8080)
                                              v
+-----------------------+        +------------+----------+
|    Discovery Server   | <~~~~> |       API Gateway      | (Port 8080)
|    (Netflix Eureka)   |        +----+-------+-------+--+
|      (Port 8761)      |             |       |       |
+-----------+-----------+             |       |       |
            ^                         |       |       |
            |     +-------------------+       |       +-------------------+
            |     |                           |                           |
            +~~~~~+                           +~~~~~+                     +~~~~~+
            |     v                           |     v                     |     v
+-----------+-----------+       +-------------+---------+       +---------+-------------+
|      User Service     |       |      Room Service     |       |    Booking Service    |
|      (Port 8081)      |       |      (Port 8082)      |       |      (Port 8083)      |
|  Auth, Users, Roles   |       | Properties, Inventory |       | Reservations, Pricing |
+-----------+-----------+       +-------------+---------+       +---------+-------------+
            |                                 ^                           |
            |                                 +--- OpenFeign Client ------+
            v                                 v                           v
   [starlight_user_db]               [starlight_room_db]        [starlight_booking_db]
   (PostgreSQL :5432)                (PostgreSQL :5432)         (PostgreSQL :5432)
```

---

## 3. Technology Stack & Prerequisites

- **Language / Runtime**: Java 21 LTS (Mandatory, verified)
- **Framework**: Spring Boot 3.3.7 & Spring Cloud 2023.0.4
- **Database**: PostgreSQL (3 independent service databases on port 5432)
- **Service Discovery**: Netflix Eureka (`discovery-server`, port 8761)
- **API Gateway**: Spring Cloud Gateway Netty (`api-gateway`, port 8080)
- **Security**: JJWT 0.12.6, Spring Security, BCrypt password hashing
- **Inter-Service Communication**: Spring Cloud OpenFeign
- **Frontend Client**: React 18, Vite, React Router DOM, CSS3 (port 5173)
- **Testing & QA**: PowerShell live verification suite, Postman collection & environment

---

## 4. Repository Structure

```
SOA PROJECT/
├── .gitignore                      # Universal ignore rules (Java, Node, Maven, Vite)
├── README.md                       # Master project documentation
├── test_flow.ps1                   # Automated 14-point live integration test script
│
├── docs/                           # Central architectural and design documentation
│   ├── LEARNING_GUIDE.md           # 15 SOA concepts with Viva Voce interview questions
│   ├── RUNNING_THE_PROJECT.md      # Detailed startup guide with exact commands
│   ├── requirements/README.md      # Functional & non-functional project specifications
│   ├── architecture/README.md      # Service topologies, boundary definitions, data flow
│   ├── api/README.md               # Gateway routing tables and REST endpoint contracts
│   ├── dti/README.md               # Design Thinking & Innovation (Survey, CJM, Persona)
│   └── testing/                    # Postman collection & environment templates
│
├── frontend/                       # Decoupled React + Vite client application
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   └── src/
│       ├── App.jsx                 # Routing & toast notification wrapper
│       ├── context/AuthContext.jsx # React auth provider & JWT decoder
│       ├── services/api.js         # Centralized API service layer (routes to :8080)
│       └── pages/                  # Home, Login, Register, Properties, Availability, Bookings...
│
└── backend/                        # Independent Spring Boot microservices
    ├── pom.xml                     # Aggregator POM for convenient batch builds
    ├── discovery-server/           # Netflix Eureka Service Registry (Port 8761)
    ├── api-gateway/                # Spring Cloud Gateway Reverse Proxy (Port 8080)
    ├── user-service/               # User Authentication & JWT Service (Port 8081)
    ├── room-service/               # Property & Room Catalog Service (Port 8082)
    └── booking-service/            # Reservations & Double-Booking Engine (Port 8083)
```

---

## 5. Port Reference & Service Endpoints

| Service Name | Port | Base Path | Key Endpoints | Database |
| :--- | :--- | :--- | :--- | :--- |
| **Discovery Server** | `8761` | `/` | Eureka Dashboard & Client Registry | In-Memory |
| **API Gateway** | `8080` | `/api/**` | Reverse proxy forwarding to microservices | None (Stateless) |
| **User Service** | `8081` | `/api/auth`, `/api/users` | Register, Login, `/api/users/me` | `starlight_user_db` |
| **Room Service** | `8082` | `/api/properties`, `/api/rooms` | Properties, Room types, Physical rooms | `starlight_room_db` |
| **Booking Service** | `8083` | `/api/bookings`, `/api/availability`| Create, Cancel, Dynamic availability | `starlight_booking_db` |
| **React Frontend** | `5173` | `/` | Responsive hospitality client interface | Browser localStorage |

---

## 6. Quick Start Guide

### Step 1: Initialize PostgreSQL Databases
```sql
CREATE DATABASE starlight_user_db;
CREATE DATABASE starlight_room_db;
CREATE DATABASE starlight_booking_db;
```

### Step 2: Start Services in Sequence
Start each service in a separate terminal:
1. `cd backend/discovery-server && mvn spring-boot:run` (Wait 10s)
2. `cd backend/room-service && mvn spring-boot:run` (Wait 10s)
3. `cd backend/user-service && mvn spring-boot:run` (Wait 10s)
4. `cd backend/booking-service && mvn spring-boot:run` (Wait 10s)
5. `cd backend/api-gateway && mvn spring-boot:run` (Wait 10s)
6. `cd frontend && npm install && npm run dev`

### Step 3: Access Application
- **Web App**: `http://localhost:5173`
- **Eureka Dashboard**: `http://localhost:8761`
- **API Gateway**: `http://localhost:8080`

### Step 4: Run Automated Verification
In Windows PowerShell from project root:
```powershell
powershell -ExecutionPolicy Bypass -File test_flow.ps1
```
*Result: All 14 integration test scenarios pass with zero failures.*

---

## 7. Pre-Seeded Demonstration Accounts

| Role | Username | Password | Access Capabilities |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin` | `admin123` | Full access: Add properties, room types, rooms, view all reservations |
| **STAFF** | `staff` | `staff123` | Operational access: View reservations, update room status |
| **GUEST** | `guest` | `guest123` | Customer access: Search availability, book rooms, cancel own reservations |

---

## 8. Academic Documentation Links

- **[Viva Voce Learning Guide](docs/LEARNING_GUIDE.md)**: Clear definitions for What, Why, How, and Viva Questions for all 15 SOA concepts.
- **[Running & Startup Guide](docs/RUNNING_THE_PROJECT.md)**: Complete command-line manual with troubleshooting tips.
- **[Architecture Deep Dive](docs/architecture/README.md)**: Diagrams, bounded contexts, OpenFeign clients, and concurrency locking.
- **[REST API Specification](docs/api/README.md)**: Full endpoint catalog with JSON request/response schemas.
- **[Design Thinking & Innovation](docs/dti/README.md)**: Structured survey questionnaires, Empathy Maps, Personas, and CJM.
- **[Testing & Postman Guide](docs/testing/README.md)**: Instructions for importing and running the Postman collection.
