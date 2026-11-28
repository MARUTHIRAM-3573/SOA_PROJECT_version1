package com.starlight.room.dto;

import com.starlight.room.entity.RoomStatus;
import jakarta.validation.constraints.NotNull;

public class RoomStatusUpdateRequest {

    @NotNull(message = "Room status is required")
    private RoomStatus status;

    public RoomStatusUpdateRequest() {
    }

    public RoomStatusUpdateRequest(RoomStatus status) {
        this.status = status;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }
}
