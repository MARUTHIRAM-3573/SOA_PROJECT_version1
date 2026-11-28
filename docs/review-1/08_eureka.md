# 08 - Service Registration & Discovery with Netflix Eureka
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. The Need for Dynamic Service Discovery
In a distributed cloud architecture, service instances are ephemeral: IP addresses change on restart, containers scale up and down dynamically, and hardcoding `localhost:8081` or static IP addresses in configuration files results in fragile, failure-prone deployments.

**Netflix Eureka** acts as the central telephone switchboard of the Starlight Stays & Resorts platform, providing real-time service registration and lookup.

---

### 2. Eureka Server Architecture
- **Port**: `8761`
- **Dashboard URL**: `http://localhost:8761`
- **Application**: `discovery-server`
- **Annotation**: `@EnableEurekaServer` on `DiscoveryServerApplication.java`

#### Configuration (`discovery-server/src/main/resources/application.yml`):
```yaml
server:
  port: 8761

eureka:
  instance:
    hostname: localhost
  client:
    register-with-eureka: false
    fetch-registry: false
    service-url:
      defaultZone: http://${eureka.instance.hostname}:${server.port}/eureka/
  server:
    enable-self-preservation: false
    eviction-interval-timer-in-ms: 5000
```

*Note on Self-Preservation*: Set to `false` during local development to rapidly evict decommissioned service instances.

---

### 3. Eureka Client Registration & Heartbeat Lifecycle
Each participating microservice (`user-service`, `room-service`, `booking-service`, and `api-gateway`) includes the `spring-cloud-starter-netflix-eureka-client` dependency and registers itself on startup:

```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
    register-with-eureka: true
    fetch-registry: true
  instance:
    prefer-ip-address: true
```

#### Registration Flow:
1. **Startup**: When `room-service` starts up on port `8082`, its `DiscoveryClient` sends an HTTP `POST` to Eureka (`/eureka/apps/ROOM-SERVICE`) with its hostname, IP, and port.
2. **Heartbeats**: Every 30 seconds, the client sends a lightweight heartbeat renewal (`PUT /eureka/apps/ROOM-SERVICE/...`).
3. **Eviction**: If Eureka misses consecutive heartbeats (default 90s), the instance is marked DOWN and removed from the active routing registry.
4. **Registry Caching**: The API Gateway and Feign clients fetch the registry every 30 seconds and cache it locally, allowing sub-millisecond local routing decisions without querying Eureka on every individual request.

---

### 4. Active Eureka Registry Snapshot
When all microservices are running, navigating to `http://localhost:8761` displays the following healthy instances:

| Application | AMIs | Availability Zones | Status |
|---|---|---|---|
| **API-GATEWAY** | n/a (1) | (1) | **UP** (1) - 10.52.34.159:api-gateway:8080 |
| **BOOKING-SERVICE** | n/a (1) | (1) | **UP** (1) - 10.52.34.159:booking-service:8083 |
| **ROOM-SERVICE** | n/a (1) | (1) | **UP** (1) - 10.52.34.159:room-service:8082 |
| **USER-SERVICE** | n/a (1) | (1) | **UP** (1) - 10.52.34.159:user-service:8081 |
