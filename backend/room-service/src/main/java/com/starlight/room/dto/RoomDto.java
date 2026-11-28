package com.starlight.room.dto;

import com.starlight.room.entity.Room;
import com.starlight.room.entity.RoomStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class RoomDto {

    private Long id;

    @NotNull(message = "Property ID is required")
    private Long propertyId;

    @NotNull(message = "Room type ID is required")
    private Long roomTypeId;

    @NotBlank(message = "Room number is required")
    private String roomNumber;

    @Min(value = 0, message = "Floor must be 0 or higher")
    private int floor = 1;

    private RoomStatus status = RoomStatus.ACTIVE;

    // Helpful details optionally enriched
    private String propertyName;
    private String roomTypeName;

    public RoomDto() {
    }

    public RoomDto(Long id, Long propertyId, Long roomTypeId, String roomNumber, int floor, RoomStatus status) {
        this.id = id;
        this.propertyId = propertyId;
        this.roomTypeId = roomTypeId;
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.status = status;
    }

    public static RoomDto fromEntity(Room r) {
        if (r == null) return null;
        return new RoomDto(
                r.getId(),
                r.getPropertyId(),
                r.getRoomTypeId(),
                r.getRoomNumber(),
                r.getFloor(),
                r.getStatus()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public Long getRoomTypeId() {
        return roomTypeId;
    }

    public void setRoomTypeId(Long roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public int getFloor() {
        return floor;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    public String getRoomTypeName() {
        return roomTypeName;
    }

    public void setRoomTypeName(String roomTypeName) {
        this.roomTypeName = roomTypeName;
    }
}
