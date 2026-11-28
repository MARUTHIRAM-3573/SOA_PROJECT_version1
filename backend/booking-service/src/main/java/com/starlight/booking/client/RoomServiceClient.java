package com.starlight.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "room-service")
public interface RoomServiceClient {

    @GetMapping("/api/properties/{id}")
    PropertyClientDto getPropertyById(@PathVariable("id") Long id);

    @GetMapping("/api/room-types/{id}")
    RoomTypeClientDto getRoomTypeById(@PathVariable("id") Long id);

    @GetMapping("/api/rooms/{id}")
    RoomClientDto getRoomById(@PathVariable("id") Long id);

    @GetMapping("/api/rooms")
    List<RoomClientDto> getRoomsByProperty(
            @RequestParam("propertyId") Long propertyId,
            @RequestParam(value = "status", required = false) String status);

    @GetMapping("/api/rooms")
    List<RoomClientDto> getAllRooms();
}
