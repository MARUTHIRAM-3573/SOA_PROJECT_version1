package com.starlight.room.dto;

import com.starlight.room.entity.Property;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PropertyDto {

    private Long id;

    @NotBlank(message = "Property name is required")
    @Size(max = 120, message = "Name cannot exceed 120 characters")
    private String name;

    @NotBlank(message = "Property code is required")
    @Size(max = 30, message = "Code cannot exceed 30 characters")
    private String code;

    private String description;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "City is required")
    private String city;

    private String state;

    @NotBlank(message = "Country is required")
    private String country;

    private String contactEmail;
    private String contactPhone;
    private boolean active = true;

    public PropertyDto() {
    }

    public PropertyDto(Long id, String name, String code, String description, String address, String city, String state, String country, String contactEmail, String contactPhone, boolean active) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.description = description;
        this.address = address;
        this.city = city;
        this.state = state;
        this.country = country;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
        this.active = active;
    }

    public static PropertyDto fromEntity(Property p) {
        if (p == null) return null;
        return new PropertyDto(
                p.getId(),
                p.getName(),
                p.getCode(),
                p.getDescription(),
                p.getAddress(),
                p.getCity(),
                p.getState(),
                p.getCountry(),
                p.getContactEmail(),
                p.getContactPhone(),
                p.isActive()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
