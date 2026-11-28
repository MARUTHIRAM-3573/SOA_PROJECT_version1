package com.starlight.room.dto;

import com.starlight.room.entity.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class RoomTypeDto {

    private Long id;

    @NotNull(message = "Property ID is required")
    private Long propertyId;

    @NotBlank(message = "Room type name is required")
    private String name;

    @NotBlank(message = "Room type code is required")
    private String code;

    private String description;

    @NotNull(message = "Base price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Base price must be greater than 0")
    private BigDecimal basePrice;

    @Min(value = 1, message = "Adult capacity must be at least 1")
    private int capacityAdults = 2;

    @Min(value = 0, message = "Child capacity cannot be negative")
    private int capacityChildren = 1;

    private boolean active = true;

    public RoomTypeDto() {
    }

    public RoomTypeDto(Long id, Long propertyId, String name, String code, String description, BigDecimal basePrice, int capacityAdults, int capacityChildren, boolean active) {
        this.id = id;
        this.propertyId = propertyId;
        this.name = name;
        this.code = code;
        this.description = description;
        this.basePrice = basePrice;
        this.capacityAdults = capacityAdults;
        this.capacityChildren = capacityChildren;
        this.active = active;
    }

    public static RoomTypeDto fromEntity(RoomType rt) {
        if (rt == null) return null;
        return new RoomTypeDto(
                rt.getId(),
                rt.getPropertyId(),
                rt.getName(),
                rt.getCode(),
                rt.getDescription(),
                rt.getBasePrice(),
                rt.getCapacityAdults(),
                rt.getCapacityChildren(),
                rt.isActive()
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public int getCapacityAdults() {
        return capacityAdults;
    }

    public void setCapacityAdults(int capacityAdults) {
        this.capacityAdults = capacityAdults;
    }

    public int getCapacityChildren() {
        return capacityChildren;
    }

    public void setCapacityChildren(int capacityChildren) {
        this.capacityChildren = capacityChildren;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
