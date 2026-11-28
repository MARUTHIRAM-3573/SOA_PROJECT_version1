# 09 - Inter-Service Communication & Spring Cloud OpenFeign
## Starlight Stays & Resorts (Project Code: S004 / PS004)

---

### 1. The Inter-Service Communication Dilemma
Under the **Database-per-Service** design pattern, `booking-service` owns the reservation records, while `room-service` owns the physical room status, room type details, base pricing, and property associations.

When a guest requests a room reservation:
1. Does the room actually exist?
2. Is the room currently active, or has it been marked for `MAINTENANCE`?
3. Does the room actually belong to the specified property?
4. What is the current base price per night for the associated room type?

Because `booking-service` is strictly forbidden from querying `starlight_room_db` via SQL, it must execute synchronous inter-service REST calls.

---

### 2. Declarative REST with Spring Cloud OpenFeign
Instead of writing low-level `HttpClient` or `RestTemplate` code with boilerplate URL formatting and response mapping, `booking-service` uses **Spring Cloud OpenFeign**.

#### Feign Client Interface (`booking-service/.../client/RoomServiceClient.java`):
```java
package com.starlight.booking.client;

import com.starlight.booking.dto.PropertyDto;
import com.starlight.booking.dto.RoomDto;
import com.starlight.booking.dto.RoomTypeDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "room-service")
public interface RoomServiceClient {

    @GetMapping("/api/properties/{id}")
    PropertyDto getPropertyById(@PathVariable("id") Long id);

    @GetMapping("/api/properties")
    List<PropertyDto> getActiveProperties(@RequestParam(value = "activeOnly", defaultValue = "true") boolean activeOnly);

    @GetMapping("/api/rooms/{id}")
    RoomDto getRoomById(@PathVariable("id") Long id);

    @GetMapping("/api/rooms")
    List<RoomDto> getRoomsByProperty(@RequestParam("propertyId") Long propertyId);

    @GetMapping("/api/room-types/{id}")
    RoomTypeDto getRoomTypeById(@PathVariable("id") Long id);
}
```

---

### 3. How Feign Integrates with Eureka & LoadBalancer
Notice that the `@FeignClient` annotation specifies:
```java
@FeignClient(name = "room-service")
```
No IP address or port is hardcoded! At runtime:
1. Spring Cloud Feign delegates name resolution to **Spring Cloud LoadBalancer**.
2. The LoadBalancer queries the local Eureka registry cache for all instances registered under the application name `ROOM-SERVICE`.
3. If multiple instances are running, round-robin load balancing selects an instance.
4. Feign serializes the method arguments into an HTTP request, invokes the target instance, and deserializes the JSON response into Java DTOs.

---

### 4. Inter-Service Validation in `BookingService.java`
During booking creation, `BookingService` leverages this inter-service communication to enforce domain integrity:

```java
// 1. Validate property existence via RoomServiceClient
PropertyDto property = roomServiceClient.getPropertyById(request.getPropertyId());
if (property == null || !property.isActive()) {
    throw new ResourceNotFoundException("Property not found or inactive with ID: " + request.getPropertyId());
}

// 2. Fetch room details via RoomServiceClient
RoomDto room = roomServiceClient.getRoomById(request.getRoomId());
if (room == null) {
    throw new ResourceNotFoundException("Room not found with ID: " + request.getRoomId());
}

// 3. Verify room belongs to the requested property
if (!room.getPropertyId().equals(request.getPropertyId())) {
    throw new ConflictException("Room " + room.getRoomNumber() + " does not belong to property " + property.getName());
}

// 4. Verify room is not in maintenance
if (room.getStatus() == RoomStatus.MAINTENANCE) {
    throw new ConflictException("Room " + room.getRoomNumber() + " is currently undergoing maintenance");
}
```

This guarantees 100% data integrity without compromising service autonomy.
