# 07 - Spring Cloud API Gateway & Ingress Architecture
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. The Role of the API Gateway
In microservice architectures, clients (such as browsers or mobile applications) should never communicate with dozens of fragmented backend microservices directly. Doing so exposes internal network topologies, creates cross-origin resource sharing (CORS) nightmares, and forces clients to manage multiple ports.

The **Spring Cloud API Gateway** (`api-gateway` running on port `8080`) serves as the single reverse proxy and traffic director for Starlight Stays & Resorts.

```
                           React Client (Port 5173)
                                      |
                                      v
                        API Gateway (Port 8080)
                                      |
            +-------------------------+-------------------------+
            | /api/auth/**            | /api/properties/**      | /api/bookings/**
            | /api/users/**           | /api/room-types/**      | /api/availability/**
            |                         | /api/rooms/**           |
            v                         v                         v
       user-service              room-service              booking-service
       (Port 8081)               (Port 8082)               (Port 8083)
```

---

### 2. Gateway Configuration & Route Predicates
The routing definitions in `api-gateway/src/main/resources/application.yml` utilize the Eureka Service Discovery protocol scheme (`lb://`):

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
      routes:
        - id: user-service-auth
          uri: lb://user-service
          predicates:
            - Path=/api/auth/**, /api/users/**

        - id: room-service
          uri: lb://room-service
          predicates:
            - Path=/api/properties/**, /api/room-types/**, /api/rooms/**

        - id: booking-service
          uri: lb://booking-service
          predicates:
            - Path=/api/bookings/**, /api/availability/**

      globalcors:
        cors-configurations:
          '[/**]':
            allowedOrigins:
              - "http://localhost:5173"
              - "http://localhost:3000"
            allowedMethods:
              - GET
              - POST
              - PUT
              - DELETE
              - PATCH
              - OPTIONS
            allowedHeaders:
              - "*"
            allowCredentials: true
```

---

### 3. Key Benefits Delivered by the Gateway
1. **Dynamic Service Resolution (`lb://`)**: If `room-service` scales to three running instances on different dynamic ports, the Gateway's LoadBalancer automatically distributes requests across all healthy instances registered with Eureka.
2. **Centralized CORS Handling**: Browser security policies restrict cross-origin requests. The Gateway terminates CORS preflight `OPTIONS` requests centrally, ensuring that backend microservices do not need duplicated CORS interceptor boilerplate.
3. **Encapsulation & IP Masking**: Backend services can be shielded behind internal private subnets or firewalls; only port `8080` needs to be open to the web or load balancer.
