package com.starlight.room.service;

import com.starlight.room.dto.PropertyDto;
import com.starlight.room.entity.Property;
import com.starlight.room.exception.ConflictException;
import com.starlight.room.exception.ResourceNotFoundException;
import com.starlight.room.repository.PropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public PropertyDto createProperty(PropertyDto dto) {
        if (propertyRepository.existsByCode(dto.getCode())) {
            throw new ConflictException("Property with code '" + dto.getCode() + "' already exists");
        }

        Property property = new Property(
                dto.getName(),
                dto.getCode().toUpperCase(),
                dto.getDescription(),
                dto.getAddress(),
                dto.getCity(),
                dto.getState(),
                dto.getCountry(),
                dto.getContactEmail(),
                dto.getContactPhone()
        );

        Property saved = propertyRepository.save(property);
        return PropertyDto.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<PropertyDto> getAllProperties() {
        return propertyRepository.findAll().stream()
                .map(PropertyDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PropertyDto> getActiveProperties() {
        return propertyRepository.findByActiveTrue().stream()
                .map(PropertyDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PropertyDto getPropertyById(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + id));
        return PropertyDto.fromEntity(property);
    }

    @Transactional
    public PropertyDto updateProperty(Long id, PropertyDto dto) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + id));

        if (!property.getCode().equalsIgnoreCase(dto.getCode()) && propertyRepository.existsByCode(dto.getCode())) {
            throw new ConflictException("Property code '" + dto.getCode() + "' is already in use");
        }

        property.setName(dto.getName());
        property.setCode(dto.getCode().toUpperCase());
        property.setDescription(dto.getDescription());
        property.setAddress(dto.getAddress());
        property.setCity(dto.getCity());
        property.setState(dto.getState());
        property.setCountry(dto.getCountry());
        property.setContactEmail(dto.getContactEmail());
        property.setContactPhone(dto.getContactPhone());
        property.setActive(dto.isActive());

        return PropertyDto.fromEntity(propertyRepository.save(property));
    }
}
