package com.starlight.room.controller;

import com.starlight.room.dto.RoomDto;
import com.starlight.room.dto.RoomStatusUpdateRequest;
import com.starlight.room.entity.RoomStatus;
import com.starlight.room.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    public ResponseEntity<RoomDto> createRoom(@Valid @RequestBody RoomDto dto) {
        RoomDto created = roomService.createRoom(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<RoomDto>> getRooms(
            @RequestParam(required = false) Long propertyId,
            @RequestParam(required = false) Long roomTypeId,
            @RequestParam(required = false) RoomStatus status) {

        if (propertyId != null && status != null) {
            return ResponseEntity.ok(roomService.getRoomsByPropertyAndStatus(propertyId, status));
        }
        if (propertyId != null) {
            return ResponseEntity.ok(roomService.getRoomsByProperty(propertyId));
        }
        if (roomTypeId != null) {
            return ResponseEntity.ok(roomService.getRoomsByRoomType(roomTypeId));
        }
        return ResponseEntity.ok(roomService.getAllRooms());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomDto> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<RoomDto> updateRoomStatus(
            @PathVariable Long id,
            @Valid @RequestBody RoomStatusUpdateRequest request) {
        return ResponseEntity.ok(roomService.updateRoomStatus(id, request));
    }
}
