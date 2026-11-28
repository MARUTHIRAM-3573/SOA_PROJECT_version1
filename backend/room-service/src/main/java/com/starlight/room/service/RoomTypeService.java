package com.starlight.room.service;

import com.starlight.room.dto.RoomTypeDto;
import com.starlight.room.entity.RoomType;
import com.starlight.room.exception.ConflictException;
import com.starlight.room.exception.ResourceNotFoundException;
import com.starlight.room.repository.PropertyRepository;
import com.starlight.room.repository.RoomTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoomTypeService {

    private final RoomTypeRepository roomTypeRepository;
    private final PropertyRepository propertyRepository;

    public RoomTypeService(RoomTypeRepository roomTypeRepository, PropertyRepository propertyRepository) {
        this.roomTypeRepository = roomTypeRepository;
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public RoomTypeDto createRoomType(RoomTypeDto dto) {
        if (!propertyRepository.existsById(dto.getPropertyId())) {
            throw new ResourceNotFoundException("Property not found with id: " + dto.getPropertyId());
        }

        if (roomTypeRepository.existsByPropertyIdAndCode(dto.getPropertyId(), dto.getCode())) {
            throw new ConflictException("Room type code '" + dto.getCode() + "' already exists for property ID " + dto.getPropertyId());
        }

        RoomType roomType = new RoomType(
                dto.getPropertyId(),
                dto.getName(),
                dto.getCode().toUpperCase(),
                dto.getDescription(),
                dto.getBasePrice(),
                dto.getCapacityAdults(),
                dto.getCapacityChildren()
        );

        return RoomTypeDto.fromEntity(roomTypeRepository.save(roomType));
    }

    @Transactional(readOnly = true)
    public List<RoomTypeDto> getAllRoomTypes() {
        return roomTypeRepository.findAll().stream()
                .map(RoomTypeDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RoomTypeDto> getRoomTypesByProperty(Long propertyId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new ResourceNotFoundException("Property not found with id: " + propertyId);
        }
        return roomTypeRepository.findByPropertyId(propertyId).stream()
                .map(RoomTypeDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RoomTypeDto getRoomTypeById(Long id) {
        RoomType rt = roomTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found with id: " + id));
        return RoomTypeDto.fromEntity(rt);
    }
}
