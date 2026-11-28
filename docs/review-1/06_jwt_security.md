# 06 - JWT Security, Cryptography & RBAC
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. Security Architecture & Threat Model
The platform implements a **Stateless Zero-Trust Security Architecture**:
1. **No Session State**: Backend microservices store zero HTTP session state in memory, allowing infinite horizontal scaling.
2. **Cryptographic Signatures**: Authenticated identities are represented via JSON Web Tokens (JWT) signed using the HMAC-SHA512 cryptographic algorithm with a high-entropy 256-bit+ secret key.
3. **Password Security**: Passwords entered by users during registration are salted and hashed using **BCrypt** with an iteration work factor of 10 (`$2a$10$...`). Plaintext passwords are never logged, never returned in DTOs, and never persisted.

---

### 2. JWT Structure & Claims
When a user logs in successfully via `/api/auth/login`, `JwtUtil` constructs and signs a JWT containing the following payload structure:

```json
{
  "sub": "jane_traveler",
  "userId": 10,
  "email": "jane@example.com",
  "fullName": "Jane Traveler",
  "role": "GUEST",
  "iat": 1790094000,
  "exp": 1790180400
}
```

- `sub`: Standard JWT Subject claim containing the unique login username.
- `userId`: Numeric unique identifier used by downstream services (e.g. `booking-service`).
- `role`: Role string (`GUEST`, `STAFF`, `ADMIN`) used for method-level security.
- `iat`: Timestamp when token was issued.
- `exp`: Token expiration timestamp (default: 24 hours / 86,400,000 milliseconds).

---

### 3. Role-Based Access Control (RBAC) Matrix

| Endpoint | Method | Public | GUEST | STAFF | ADMIN | Protection Mechanism |
|---|---|:---:|:---:|:---:|:---:|---|
| `/api/auth/register` | `POST` | Yes | Yes | Yes | Yes | `permitAll()` |
| `/api/auth/login` | `POST` | Yes | Yes | Yes | Yes | `permitAll()` |
| `/api/properties` (Browse) | `GET` | Yes | Yes | Yes | Yes | `permitAll()` |
| `/api/availability` (Search) | `GET` | Yes | Yes | Yes | Yes | `permitAll()` |
| `/api/users/me` | `GET` | No | Yes | Yes | Yes | `authenticated()` |
| `/api/users` (Directory) | `GET` | No | No | Yes | Yes | `@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")` |
| `/api/properties` (Create) | `POST` | No | No | No | Yes | Admin Role Required |
| `/api/room-types` (Create) | `POST` | No | No | No | Yes | Admin Role Required |
| `/api/rooms` (Create) | `POST` | No | No | No | Yes | Admin Role Required |
| `/api/rooms/{id}/status` | `PUT` | No | No | Yes | Yes | Staff / Admin Required |
| `/api/bookings` (Create) | `POST` | No | Yes | Yes | Yes | `authenticated()` |
| `/api/bookings/user/{id}` | `GET` | No | Yes* | Yes | Yes | User matching ID or Staff/Admin |
| `/api/bookings` (Global) | `GET` | No | No | Yes | Yes | Staff / Admin Required |
| `/api/bookings/{id}/cancel` | `POST` | No | Yes* | Yes | Yes | Booking owner or Staff/Admin |

*\*GUEST users may only inspect and cancel reservations registered to their own `userId`.*

---

### 4. Handling 401 Unauthorized vs 403 Forbidden
The security filter chain differentiates between authentication and authorization failures:
- **HTTP 401 Unauthorized**: Returned when an incoming request attempts to access an authenticated endpoint with an invalid, expired, or absent JWT.
- **HTTP 403 Forbidden**: Returned when a valid JWT is provided, but the user's role lacks the required permission (for example, a `GUEST` attempting to call `/api/users` or `/api/properties` creation).
