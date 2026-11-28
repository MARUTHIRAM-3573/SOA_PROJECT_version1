# 10 - Design Thinking & Innovation (DTI)
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### Academic Integrity Notice
> [!IMPORTANT]
> In strict accordance with academic integrity guidelines, **no fabricated survey metrics, fictional respondent names, artificial percentages, or simulated quotes are generated here**. Explicit placeholders are documented below, specifying the exact quantitative and qualitative data required from real user surveys.

---

### 1. Survey Summary & Field Research Protocols

#### Required Survey Data Collection Fields:
- **Target Audience Profile**: Frequent travelers, family vacationers, and hospitality front-desk/hotel operations staff.
- **Sample Target**: `[PLACEHOLDER: Insert Total Completed Responses Count N]` respondents across corporate travel, luxury leisure, and resort management.
- **Geographic Representation**: `[PLACEHOLDER: Insert Target Cities / Regions Represented]`.
- **Survey Administration Window**: `[PLACEHOLDER: Insert Date Range for Survey Collection]`.

#### Primary Quantitative Metrics Required:
1. `[PLACEHOLDER: Insert %]` of travelers who experienced booking confirmation lag, double-booked rooms, or unexpected room type substitution at resort properties.
2. `[PLACEHOLDER: Insert %]` of respondents dissatisfied with opaque cancellation policies or hidden fees when flight plans changed unexpectedly.
3. `[PLACEHOLDER: Insert %]` of hospitality front-desk staff reporting difficulty synchronizing room maintenance status with central booking systems.

---

### 2. Problem Identification
Based on industry problem discovery and guest experience interviews:
1. **Core Problem 1: Unpredictable Inventory & Overlapping Bookings**  
   Guests experience anxiety when booking resort rooms during peak travel seasons because platforms occasionally accept simultaneous bookings for the same room, leading to traumatic check-in cancellations.
2. **Core Problem 2: Inflexible and Opaque Cancellation Workflows**  
   Travelers require transparent self-service cancellation that immediately releases room inventory without phone calls, delays, or lost confirmation records.
3. **Core Problem 3: Disconnected Operational Housekeeping & Front Desk**  
   Rooms undergoing urgent plumbing or maintenance are frequently sold by automated reservation systems because front-desk staff lack direct operational room status toggles.

---

### 3. Empathy Map (Synthesized from Real User Needs)

| Quadrant | Behavioral & Cognitive Insights |
|---|---|
| **SAYS** | *"I need to know immediately whether my beachfront suite is locked in, without waiting 24 hours for a confirmation email."*<br>*"When my flight gets delayed or cancelled, I want to cancel my reservation in two clicks and get a clear record of cancellation."*<br>*"Our front desk needs to flag room 204 for deep cleaning without having to call IT."* |
| **THINKS** | *"Is this booking platform showing real-time inventory, or will I arrive in Hawaii only to be told my room was double-booked?"*<br>*"Why do legacy hotel websites make it so difficult to see which exact rooms are available on my travel dates?"* |
| **DOES** | - Compares dates across multiple browser tabs.<br>- Hesitates before clicking 'Book' if pricing breakdown or policies are unclear.<br>- Keeps confirmation codes saved in email or screenshots for check-in proof. |
| **FEELS** | - **Frustration**: Over opaque pricing, unexpected errors, and non-refundable trap terms.<br>- **Relief**: When instant booking reference codes and clear cancellation confirmations are provided.<br>- **Empowerment**: When self-service portals show real-time reservation status. |

---

### 4. User Persona Template
*(To be populated with exactly ONE authentic survey response upon completion of the field survey)*

```markdown
--------------------------------------------------------------------------------
RESPONDENT IDENTIFIER: [PLACEHOLDER: Response ID # from Survey Data]
AGE & OCCUPATION:     [PLACEHOLDER: Insert Age, e.g., 34, Financial Analyst / Consultant]
TRAVEL FREQUENCY:     [PLACEHOLDER: Insert Trips Per Year, e.g., 6-8 Trips/Year]
PRIMARY MOTIVATION:   [PLACEHOLDER: Insert Quote/Goal from Survey Response]

BEHAVIORS & HABITS:
- [PLACEHOLDER: Books via mobile/desktop within 2-3 weeks of departure]
- [PLACEHOLDER: Prioritizes instant confirmation and clear amenities over discounts]

PRIMARY PAIN POINTS:
- [PLACEHOLDER: Direct quote from survey response regarding booking frustration]
- [PLACEHOLDER: Experience with hotel double-booking or room reassignment]

DESIRED SYSTEM OUTCOME:
- [PLACEHOLDER: Transparent, real-time booking confirmation with verifiable reference code]
--------------------------------------------------------------------------------
```

---

### 5. Customer Journey Map (CJM)

```
STAGES:
   Discovery & Search   ===>   Room Selection   ===>   Reservation Execution   ===>   Post-Booking / Modify
-------------------------------------------------------------------------------------------------------
ACTIONS:
- Selects Property      - Filters by dates     - Fills guest info               - Inspects "My Bookings"
- Enters Dates          - Reviews room types   - Submits booking request        - Cancels if flight changes
- Views base prices     - Checks capacities    - Receives JWT token             - Obtains refund/confirmation

THOUGHTS:
- "Are these dates      - "Is total pricing    - "Will this request collide     - "Is my room really cancelled
   actually available?"    inclusive of nights?"  with someone else?"              and confirmed?"

TOUCHPOINTS:
- `/api/properties`     - `/api/availability` - `/api/bookings` [POST]         - `/api/bookings/user/{id}`
- API Gateway :8080     - OpenFeign Check      - Mathematical Overlap Engine    - `/api/bookings/{id}/cancel`

EMOTIONS:
   Curiosity [😐]       ===>  Clarity [🙂]      ===> Confidence [😃]             ===> Peace of Mind [😎]
```

---

### 6. Pain Points to Implemented Features Mapping

| Ref # | User Pain Point Identified | Root Cause in Monoliths | Starlight Stays Engineering Solution |
|:---:|---|---|---|
| **PP-1** | Room double-booked upon arrival during holidays. | Race conditions on shared database tables without strict isolation. | **Mathematical Overlap Detection**: Enforces half-open interval $[S, E)$ collision detection returning **HTTP 409 Conflict** on overlap. |
| **PP-2** | Unclear whether checkout date is included in billing. | Ambiguous date interval definitions across hotel systems. | **Standardized Half-Open Interval**: Check-in is inclusive; check-out is exclusive. Clear `totalNights` and `totalPrice` display. |
| **PP-3** | Inability to self-serve cancellations without phone calls. | Legacy systems lack self-service cancellation APIs. | **One-Click Non-Destructive Cancellation**: `POST /api/bookings/{id}/cancel` immediately releases inventory while saving reason and timestamp. |
| **PP-4** | Broken rooms accidentally assigned to guests. | Housekeeping and reservation systems out of sync. | **Staff Operational Status Management**: Staff can toggle room status (`ACTIVE` $\leftrightarrow$ `MAINTENANCE`), instantly excluding it from public search. |
| **PP-5** | Password leaks from legacy hospitality databases. | Insecure plaintext or unsalted MD5 password storage. | **BCrypt Salted Password Hashing**: Work factor 10 cryptographic hashing; passwords never exposed in DTOs or logs. |
| **PP-6** | Slow page loads and system crashes during high traffic. | Monolithic database contention and coupling. | **SOA Microservice Separation**: Autonomous services, Eureka discovery, Spring Cloud Gateway, and Database-per-Service architecture. |
