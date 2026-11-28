# Design Thinking & Innovation (DTI) Documentation
## Starlight Stays & Resorts (SOA S004 / PS004)
**Course Component**: Design Thinking & Innovation (DTI)  
**System**: Multi-Property Hospitality Reservation & Management System  
**Academic Requirement Compliance**: Zero Fabricated Data — Explicit Placeholders for Student Survey Integration  

---

## 1. Survey Summary (Methodology & Placeholders)

> [!IMPORTANT]
> **Academic Integrity Notice**: No survey numbers, percentages, participant names, or demographic distributions have been fabricated. The template below outlines the survey structure, interview questions, and data slots ready to receive the student's real survey responses.

### 1.1 Research Objectives
1. Identify primary pain points experienced by leisure and business travelers during online hotel/resort room booking.
2. Evaluate user experiences regarding room availability accuracy and double-booking incidents.
3. Determine guest expectations for self-service cancellation and instant inventory restoration.
4. Assess property staff operational workflows for managing multi-property room inventory.

### 1.2 Survey Instrument / Questionnaire
The survey administered to target users comprises the following questions:
- **Q1 (Travel Profile)**: *How many times per year do you reserve resort or hotel accommodations online?*
- **Q2 (Platform Friction)**: *What is the most frustrating issue you encounter when booking accommodations online?*
- **Q3 (Availability Reliability)**: *Have you ever arrived at a hotel or completed checkout only to find your room was unavailable or double-booked?*
- **Q4 (Pricing & Dates)**: *How often do checkout totals differ from initially displayed nightly rates due to hidden resort fees or inflexible date logic?*
- **Q5 (Self-Service Cancellation)**: *When travel plans change, how important is immediate self-service reservation cancellation without phone/email delay?*
- **Q6 (Staff Operations)**: *For hotel staff: What challenges arise when managing room statuses (active vs maintenance) across multiple properties?*

### 1.3 Survey Data Placeholders (Awaiting Student Data)
*The student will insert the verified quantitative counts and qualitative summaries into these placeholder blocks:*

```
[SURVEY METRIC PLACEHOLDER: Total Sample Size (N)]
Required Information: Total number of survey participants surveyed (e.g., N = __).

[SURVEY METRIC PLACEHOLDER: Demographics Breakdown]
Required Information: Age brackets, occupation types, and primary booking device (Mobile vs Desktop).

[SURVEY METRIC PLACEHOLDER: Quantitative Response Distributions]
- Q1 Frequency Distribution: [Insert student response counts]
- Q2 Common Friction Categories: [Insert student category rankings]
- Q3 Incident Rate of Double-Booking/Unavailability: [Insert student percentage]
- Q4 Date & Pricing Clarity Satisfaction: [Insert student score]
- Q5 Demand for Instant Self-Service Cancellation: [Insert student percentage]

[SURVEY METRIC PLACEHOLDER: Verbatim User Quotes from Survey]
- Respondent A: "[Insert actual student survey quotation]"
- Respondent B: "[Insert actual student survey quotation]"
- Respondent C: "[Insert actual student survey quotation]"
```

---

## 2. Problem Identification

Based on standard domain inquiry into hospitality booking platforms, the following core problems were identified:

1. **Unreliable Inventory & Double Bookings**:
   - Guests book rooms that were concurrently reserved by another user during peak promotional windows.
   - Traditional systems lack atomic interval overlap checks, resulting in embarrassing check-in rejections.
2. **Stale Availability Queries**:
   - Many hotel portals use static `is_available` boolean flags instead of date-range intersection algorithms, showing false availability that fails at checkout.
3. **Rigid Cancellation Workflows**:
   - Guests cannot easily cancel reservations online; cancellations often take hours or days to release inventory back to the resort.
4. **Decentralized Multi-Property Visibility**:
   - Hospitality groups managing diverse properties (e.g. beach resorts, mountain lodges) lack a unified system where guests can explore multiple destinations and staff can monitor rooms per property.
5. **Security & Role Clarity**:
   - Unauthenticated access to guest reservations, lack of role segregation between front-desk staff and system administrators.

---

## 3. Empathy Map

The Empathy Map captures the cognitive and emotional state of the hospitality customer based on user research inquiries.

```
+------------------------------------------------------+------------------------------------------------------+
|                         SAYS                         |                        THINKS                        |
| [PLACEHOLDER: Insert authentic student quote]        | [PLACEHOLDER: Insert authentic user thought]         |
| - "I want to see real available rooms for my dates"   | - "Will my family really have a room when we land?"  |
| - "I hate having to call customer care to cancel"    | - "Why do other sites say available then fail?"      |
| - "I need immediate confirmation with a reference"   | - "Is this resort verified and secure?"              |
+------------------------------------------------------+------------------------------------------------------+
|                         DOES                         |                        FEELS                         |
| [PLACEHOLDER: Insert authentic observed behaviors]   | [PLACEHOLDER: Insert authentic user emotional state] |
| - Compares dates across multiple resort destinations | - Anxious about double bookings during peak season   |
| - Checks room types, floor, and guest capacities     | - Frustrated by unexpected hidden checkout errors    |
| - Cancels promptly when schedule changes occur       | - Reassured by instant reference codes and refunds   |
+------------------------------------------------------+------------------------------------------------------+
```

---

## 4. Persona (Based on One Actual Survey Response)

> [!NOTE]
> In accordance with academic guidelines, this persona is structured to reflect **ONE single, authentic survey response** once the student supplies the survey dataset. The template below specifies the exact fields required.

### Persona Template

| Field | Persona Specification (Awaiting Student Survey Record) |
| :--- | :--- |
| **Participant Reference** | `[Insert Survey Response ID — e.g., Respondent #14]` |
| **Archetype Name** | `[Insert Representative Name based on Respondent #14]` |
| **Age & Occupation** | `[Insert Age and Occupation from Respondent #14]` |
| **Location & Household** | `[Insert City/Region and Travel Group Size from Respondent #14]` |
| **Annual Trip Frequency** | `[Insert Response to Q1 from Respondent #14]` |
| **Primary Goal** | `[Insert Stated Primary Booking Goal from Respondent #14]` |
| **Greatest Frustration** | `[Insert Response to Q2/Q3 from Respondent #14]` |
| **Key Decision Factor** | `[Insert Deciding Factor: e.g., Transparent Pricing / Immediate Cancellation]` |
| **Authentic User Quote** | `"[Insert Direct Quotation from Respondent #14]"` |

---

## 5. Customer Journey Map (CJM)

The CJM traces the end-to-end guest journey across five experiential phases, connecting user touchpoints with Starlight Stays system components.

| Stage | User Actions | Touchpoints | User Thoughts / Emotions | Potential Friction / Pain Points | Starlight SOA Capability |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Discover** | Browses luxury resorts across destinations (Maui, Aspen). | Web Portal (`/properties`) via API Gateway | *"I want a clean overview of properties with photos and location details."* | Slow loading, cluttered third-party advertisements. | Dedicated `room-service` Property catalog exposed via API Gateway. |
| **2. Search Availability** | Selects check-in date, check-out date, and property. | Availability Engine (`/availability`) | *"Are there deluxe rooms available for Oct 10 to Oct 15?"* | False availability indicators, slow search queries. | **Dynamic Availability Calculation**: Real-time interval difference of active rooms minus active bookings. |
| **3. Reservation** | Selects specific room, enters guest details, confirms. | Booking Checkout (`/booking`) | *"I hope nobody books this room while I am entering my information."* | Race conditions, double-booked rooms, checkout crashes. | **Double-Booking Prevention Engine**: Enforces strict interval overlap check; returns HTTP 409 on collision. |
| **4. Confirmation** | Receives reference code (`SL-2026-XXXX`). | Booking Confirmation | *"Relieved! I have an instant booking reference code."* | Missing confirmation, unclear reservation status. | Instant JSON response, persisted in PostgreSQL `starlight_booking_db` with `CONFIRMED` status. |
| **5. Management / Cancellation** | Views booking history; cancels if travel dates change. | My Bookings (`/my-bookings`) | *"My conference got rescheduled; I need to cancel without a penalty call."* | Complex cancellation forms, delayed inventory release. | **Soft Cancellation Workflow**: Status updates to `CANCELLED` and room is immediately restored to available inventory. |

---

## 6. Pain Points → Proposed Features Mapping

| # | Identified User / Staff Pain Point | Root Cause in Legacy Systems | Starlight Stays SOA Innovation / Feature | Microservice Responsible |
| :--- | :--- | :--- | :--- | :--- |
| **PP-1** | **Double-Booking Disasters**: Two guests receive confirmations for the same room on overlapping dates. | Naive static booking checks or missing transaction isolation. | **Atomic Half-Open Interval Overlap Engine**: Evaluates `existing.checkIn < requested.checkOut AND existing.checkOut > requested.checkIn`. Rejects overlaps with **HTTP 409 Conflict**. | `booking-service` |
| **PP-2** | **Inaccurate Availability**: Guests select rooms only to be rejected after payment details are entered. | Stale cache or boolean flags not accounting for date windows. | **Real-Time Dynamic Availability**: Inter-service query via OpenFeign fetching active physical rooms and subtracting active bookings in requested window. | `booking-service` + `room-service` |
| **PP-3** | **Delayed Inventory Restoration**: Cancelled rooms remain locked for hours, causing lost resort revenue. | Batch processing or manual staff unblocking of cancelled rooms. | **Immediate Soft Cancellation**: Booking status changes to `CANCELLED` (preserving audit history) and room instantly reappears in search queries. | `booking-service` |
| **PP-4** | **Unprotected Guest Data & Unregulated Access**: Guests seeing other guests' bookings; staff lacking operational tools. | Monolithic shared session state or missing token-based RBAC. | **Stateless JWT + Multi-Tier RBAC**: Cryptographic tokens carrying `GUEST`, `STAFF`, and `ADMIN` roles; secured behind Spring Cloud Gateway. | `user-service` + `api-gateway` |
| **PP-5** | **Maintenance Status Ignored**: Damaged or cleaning rooms booked by unsuspecting guests. | Lack of physical room state management distinct from room categories. | **Physical Room Operational Statuses**: Rooms support `ACTIVE`, `MAINTENANCE`, `INACTIVE`. Only `ACTIVE` rooms are queryable for bookings. | `room-service` |
| **PP-6** | **Single Point of Failure**: Outage in room catalog crashes guest authentication. | Monolithic architectures sharing single application process and database. | **Decoupled SOA Architecture**: Independent microservices with dedicated PostgreSQL databases, discoverable via Netflix Eureka. | All Microservices |
