package com.starlight.room.service;

import com.starlight.room.dto.*;
import com.starlight.room.entity.Property;
import com.starlight.room.entity.Room;
import com.starlight.room.entity.RoomStatus;
import com.starlight.room.entity.RoomType;
import com.starlight.room.exception.ResourceNotFoundException;
import com.starlight.room.repository.PropertyRepository;
import com.starlight.room.repository.RoomRepository;
import com.starlight.room.repository.RoomTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private RoomTypeRepository roomTypeRepository;

    @InjectMocks
    private PropertyService propertyService;

    @InjectMocks
    private RoomService roomService;

    private Property sampleProperty;
    private Room sampleRoom;
    private RoomType sampleRoomType;

    @BeforeEach
    void setUp() {
        sampleProperty = new Property();
        sampleProperty.setId(1L);
        sampleProperty.setName("Starlight Maui Ocean Resort");
        sampleProperty.setCode("SL-MAUI-01");
        sampleProperty.setCity("Maui");
        sampleProperty.setCountry("United States");
        sampleProperty.setActive(true);

        sampleRoomType = new RoomType();
        sampleRoomType.setId(1L);
        sampleRoomType.setPropertyId(1L);
        sampleRoomType.setName("Deluxe Oceanfront Suite");
        sampleRoomType.setCode("DOS-01");
        sampleRoomType.setBasePrice(new BigDecimal("350.00"));

        sampleRoom = new Room();
        sampleRoom.setId(101L);
        sampleRoom.setPropertyId(1L);
        sampleRoom.setRoomTypeId(1L);
        sampleRoom.setRoomNumber("101");
        sampleRoom.setFloor(1);
        sampleRoom.setStatus(RoomStatus.ACTIVE);
    }

    @Test
    @DisplayName("Property Service: Retrieve all active properties")
    void testGetActiveProperties() {
        when(propertyRepository.findByActiveTrue()).thenReturn(List.of(sampleProperty));

        List<PropertyDto> properties = propertyService.getActiveProperties();

        assertNotNull(properties);
        assertEquals(1, properties.size());
        assertEquals("Starlight Maui Ocean Resort", properties.get(0).getName());
        assertTrue(properties.get(0).isActive());
    }

    @Test
    @DisplayName("Property Service: Non-existent property throws ResourceNotFoundException (404)")
    void testGetPropertyById_NotFound() {
        when(propertyRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                propertyService.getPropertyById(999L)
        );
    }

    @Test
    @DisplayName("Room Service: Retrieve physical rooms by property")
    void testGetRoomsByProperty() {
        when(propertyRepository.existsById(1L)).thenReturn(true);
        when(roomRepository.findByPropertyId(1L)).thenReturn(List.of(sampleRoom));
        when(propertyRepository.findAll()).thenReturn(List.of(sampleProperty));
        when(roomTypeRepository.findAll()).thenReturn(List.of(sampleRoomType));

        List<RoomDto> rooms = roomService.getRoomsByProperty(1L);

        assertNotNull(rooms);
        assertEquals(1, rooms.size());
        assertEquals("101", rooms.get(0).getRoomNumber());
        assertEquals(RoomStatus.ACTIVE, rooms.get(0).getStatus());
        assertEquals("Starlight Maui Ocean Resort", rooms.get(0).getPropertyName());
    }

    @Test
    @DisplayName("Room Service: Update operational room status (e.g., ACTIVE -> MAINTENANCE)")
    void testUpdateRoomStatus_Success() {
        when(roomRepository.findById(101L)).thenReturn(Optional.of(sampleRoom));
        when(roomRepository.save(any(Room.class))).thenAnswer(i -> i.getArgument(0));
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(sampleProperty));
        when(roomTypeRepository.findById(1L)).thenReturn(Optional.of(sampleRoomType));

        RoomDto updated = roomService.updateRoomStatus(101L, new RoomStatusUpdateRequest(RoomStatus.MAINTENANCE));

        assertNotNull(updated);
        assertEquals(RoomStatus.MAINTENANCE, updated.getStatus());
        verify(roomRepository, times(1)).save(sampleRoom);
    }

    @Test
    @DisplayName("Room Service: Non-existent room throws ResourceNotFoundException (404)")
    void testGetRoomById_NotFound() {
        when(roomRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                roomService.getRoomById(999L)
        );
    }
}
