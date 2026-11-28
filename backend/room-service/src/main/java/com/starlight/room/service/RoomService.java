package com.starlight.room.service;

import com.starlight.room.dto.RoomDto;
import com.starlight.room.dto.RoomStatusUpdateRequest;
import com.starlight.room.entity.Property;
import com.starlight.room.entity.Room;
import com.starlight.room.entity.RoomStatus;
import com.starlight.room.entity.RoomType;
import com.starlight.room.exception.ConflictException;
import com.starlight.room.exception.ResourceNotFoundException;
import com.starlight.room.repository.PropertyRepository;
import com.starlight.room.repository.RoomRepository;
import com.starlight.room.repository.RoomTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final PropertyRepository propertyRepository;

    public RoomService(RoomRepository roomRepository, RoomTypeRepository roomTypeRepository, PropertyRepository propertyRepository) {
        this.roomRepository = roomRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public RoomDto createRoom(RoomDto dto) {
        Property property = propertyRepository.findById(dto.getPropertyId())
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + dto.getPropertyId()));

        RoomType roomType = roomTypeRepository.findById(dto.getRoomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found with id: " + dto.getRoomTypeId()));

        if (!roomType.getPropertyId().equals(dto.getPropertyId())) {
            throw new ConflictException("Room type ID " + dto.getRoomTypeId() + " does not belong to Property ID " + dto.getPropertyId());
        }

        if (roomRepository.existsByPropertyIdAndRoomNumber(dto.getPropertyId(), dto.getRoomNumber())) {
            throw new ConflictException("Room number '" + dto.getRoomNumber() + "' already exists for property '" + property.getName() + "'");
        }

        Room room = new Room(
                dto.getPropertyId(),
                dto.getRoomTypeId(),
                dto.getRoomNumber(),
                dto.getFloor(),
                dto.getStatus() != null ? dto.getStatus() : RoomStatus.ACTIVE
        );

        Room saved = roomRepository.save(room);
        RoomDto result = RoomDto.fromEntity(saved);
        result.setPropertyName(property.getName());
        result.setRoomTypeName(roomType.getName());
        return result;
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getAllRooms() {
        List<Room> rooms = roomRepository.findAll();
        return enrichRoomDtos(rooms);
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getRoomsByProperty(Long propertyId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new ResourceNotFoundException("Property not found with id: " + propertyId);
        }
        List<Room> rooms = roomRepository.findByPropertyId(propertyId);
        return enrichRoomDtos(rooms);
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getRoomsByPropertyAndStatus(Long propertyId, RoomStatus status) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new ResourceNotFoundException("Property not found with id: " + propertyId);
        }
        List<Room> rooms = roomRepository.findByPropertyIdAndStatus(propertyId, status);
        return enrichRoomDtos(rooms);
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getRoomsByRoomType(Long roomTypeId) {
        if (!roomTypeRepository.existsById(roomTypeId)) {
            throw new ResourceNotFoundException("Room type not found with id: " + roomTypeId);
        }
        List<Room> rooms = roomRepository.findByRoomTypeId(roomTypeId);
        return enrichRoomDtos(rooms);
    }

    @Transactional(readOnly = true)
    public RoomDto getRoomById(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
        RoomDto dto = RoomDto.fromEntity(room);
        propertyRepository.findById(room.getPropertyId()).ifPresent(p -> dto.setPropertyName(p.getName()));
        roomTypeRepository.findById(room.getRoomTypeId()).ifPresent(rt -> dto.setRoomTypeName(rt.getName()));
        return dto;
    }

    @Transactional
    public RoomDto updateRoomStatus(Long id, RoomStatusUpdateRequest request) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        room.setStatus(request.getStatus());
        Room saved = roomRepository.save(room);
        return getRoomById(saved.getId());
    }

    private List<RoomDto> enrichRoomDtos(List<Room> rooms) {
        Map<Long, String> propertyNames = propertyRepository.findAll().stream()
                .collect(Collectors.toMap(Property::getId, Property::getName, (a, b) -> a));

        Map<Long, String> roomTypeNames = roomTypeRepository.findAll().stream()
                .collect(Collectors.toMap(RoomType::getId, RoomType::getName, (a, b) -> a));

        return rooms.stream().map(r -> {
            RoomDto dto = RoomDto.fromEntity(r);
            dto.setPropertyName(propertyNames.get(r.getPropertyId()));
            dto.setRoomTypeName(roomTypeNames.get(r.getRoomTypeId()));
            return dto;
        }).collect(Collectors.toList());
    }
}
