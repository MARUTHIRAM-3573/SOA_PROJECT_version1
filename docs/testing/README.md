# Testing & Validation Guide
## Starlight Stays & Resorts (SOA S004 / PS004)

### Purpose of this Directory
This directory contains Postman collections, environment configuration templates, end-to-end integration test checklists, and validation instructions for academic review.

### Testing Strategy
1. **Service-Level Unit & Integration Tests**:
   - Spring Boot Test slices (`@SpringBootTest`, `@WebMvcTest`).
   - Mocking downstream HTTP requests using Mockito / WireMock where applicable.
2. **Gateway-Level Postman Collections**:
   - Comprehensive test suites testing all endpoints exclusively through the API Gateway on port `8080`.
   - Tests for authentication token issuance and passing `Authorization: Bearer <token>`.
3. **Concurrency & Double-Booking Prevention Tests**:
   - Rapid overlapping reservation tests to verify that identical room inventory cannot be double-booked across overlapping date windows.
4. **Resilience & Discovery Validation**:
   - Verifying service registration in the Eureka Dashboard at `http://localhost:8761`.
   - Dynamic routing through Spring Cloud Gateway when instances register or unregister.
