package com.starlight.booking.service;

import com.starlight.booking.client.*;
import com.starlight.booking.dto.AvailableRoomDto;
import com.starlight.booking.dto.BookingCreateRequest;
import com.starlight.booking.dto.BookingResponseDto;
import com.starlight.booking.entity.Booking;
import com.starlight.booking.entity.BookingStatus;
import com.starlight.booking.exception.BookingConflictException;
import com.starlight.booking.exception.InvalidDateRangeException;
import com.starlight.booking.exception.ResourceNotFoundException;
import com.starlight.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomServiceClient roomServiceClient;

    @InjectMocks
    private BookingService bookingService;

    private PropertyClientDto sampleProperty;
    private RoomClientDto sampleRoom;
    private RoomTypeClientDto sampleRoomType;

    @BeforeEach
    void setUp() {
        sampleProperty = new PropertyClientDto();
        sampleProperty.setId(1L);
        sampleProperty.setName("Starlight Ocean Resort");

        sampleRoom = new RoomClientDto();
        sampleRoom.setId(101L);
        sampleRoom.setPropertyId(1L);
        sampleRoom.setRoomTypeId(1L);
        sampleRoom.setRoomNumber("101");
        sampleRoom.setStatus("ACTIVE");

        sampleRoomType = new RoomTypeClientDto();
        sampleRoomType.setId(1L);
        sampleRoomType.setName("Deluxe Oceanfront Suite");
        sampleRoomType.setBasePrice(new BigDecimal("350.00"));
        sampleRoomType.setCapacityAdults(2);
        sampleRoomType.setCapacityChildren(1);
    }

    @Test
    @DisplayName("Create Booking: Successfully creates confirmed booking with correct pricing")
    void testCreateBooking_Success() {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = LocalDate.now().plusDays(15);

        BookingCreateRequest request = new BookingCreateRequest();
        request.setUserId(1L);
        request.setPropertyId(1L);
        request.setRoomTypeId(1L);
        request.setRoomId(101L);
        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        request.setGuestName("Alice Smith");
        request.setGuestEmail("alice@example.com");
        request.setGuestPhone("+1-555-0100");
        request.setNumberOfGuests(2);

        when(roomServiceClient.getPropertyById(1L)).thenReturn(sampleProperty);
        when(roomServiceClient.getRoomById(101L)).thenReturn(sampleRoom);
        when(roomServiceClient.getRoomTypeById(1L)).thenReturn(sampleRoomType);
        when(bookingRepository.findOverlappingBookings(eq(101L), eq(checkIn), eq(checkOut), anyCollection()))
                .thenReturn(Collections.emptyList());

        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking b = invocation.getArgument(0);
            b.setId(10L);
            return b;
        });

        BookingResponseDto response = bookingService.createBooking(request);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals(BookingStatus.CONFIRMED, response.getStatus());
        assertEquals(new BigDecimal("1750.00"), response.getTotalAmount()); // 5 nights * $350
        assertTrue(response.getBookingReference().startsWith("SL-"));
        assertEquals("101", response.getRoomNumber());
    }

    @Test
    @DisplayName("Critical Double-Booking Rule: Overlapping dates (June 10-15 vs June 12-14) rejected with HTTP 409 Conflict")
    void testCreateBooking_OverlappingDates_Throws409Conflict() {
        LocalDate checkIn = LocalDate.now().plusDays(12);
        LocalDate checkOut = LocalDate.now().plusDays(14);

        BookingCreateRequest request = new BookingCreateRequest();
        request.setUserId(2L);
        request.setPropertyId(1L);
        request.setRoomTypeId(1L);
        request.setRoomId(101L);
        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        request.setGuestName("Bob Overlap");
        request.setGuestEmail("bob@example.com");
        request.setNumberOfGuests(1);

        when(roomServiceClient.getPropertyById(1L)).thenReturn(sampleProperty);
        when(roomServiceClient.getRoomById(101L)).thenReturn(sampleRoom);
        when(roomServiceClient.getRoomTypeById(1L)).thenReturn(sampleRoomType);

        // Simulate existing booking: June 10 -> June 15
        Booking existingBooking = new Booking();
        existingBooking.setId(1L);
        existingBooking.setBookingReference("SL-2026-EXISTING");
        existingBooking.setCheckInDate(LocalDate.now().plusDays(10));
        existingBooking.setCheckOutDate(LocalDate.now().plusDays(15));
        existingBooking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findOverlappingBookings(eq(101L), eq(checkIn), eq(checkOut), anyCollection()))
                .thenReturn(List.of(existingBooking));

        BookingConflictException ex = assertThrows(BookingConflictException.class, () ->
                bookingService.createBooking(request)
        );

        assertTrue(ex.getMessage().contains("already booked"));
        assertTrue(ex.getMessage().contains("Overlapping reservations are strictly forbidden"));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    @DisplayName("Boundary Date Rule: Check-out matching existing check-in (June 10-15 vs June 15-18) is Allowed")
    void testCreateBooking_BoundaryDate_Allowed() {
        // Existing: Day 10 -> Day 15
        // Requested: Day 15 -> Day 18 (Boundary check-out / check-in date)
        LocalDate checkIn = LocalDate.now().plusDays(15);
        LocalDate checkOut = LocalDate.now().plusDays(18);

        BookingCreateRequest request = new BookingCreateRequest();
        request.setUserId(3L);
        request.setPropertyId(1L);
        request.setRoomTypeId(1L);
        request.setRoomId(101L);
        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        request.setGuestName("Charlie Boundary");
        request.setGuestEmail("charlie@example.com");
        request.setNumberOfGuests(2);

        when(roomServiceClient.getPropertyById(1L)).thenReturn(sampleProperty);
        when(roomServiceClient.getRoomById(101L)).thenReturn(sampleRoom);
        when(roomServiceClient.getRoomTypeById(1L)).thenReturn(sampleRoomType);

        // Half-open interval [S, E) means existing Day 10-15 does NOT overlap with Day 15-18
        when(bookingRepository.findOverlappingBookings(eq(101L), eq(checkIn), eq(checkOut), anyCollection()))
                .thenReturn(Collections.emptyList());

        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking b = invocation.getArgument(0);
            b.setId(20L);
            return b;
        });

        BookingResponseDto response = bookingService.createBooking(request);

        assertNotNull(response);
        assertEquals(BookingStatus.CONFIRMED, response.getStatus());
        assertEquals(new BigDecimal("1050.00"), response.getTotalAmount()); // 3 nights * $350
        verify(bookingRepository, times(1)).save(any(Booking.class));
    }

    @Test
    @DisplayName("Date Validation: Past dates throw InvalidDateRangeException (400 Bad Request)")
    void testCreateBooking_PastDates_ThrowsBadRequest() {
        BookingCreateRequest request = new BookingCreateRequest();
        request.setCheckInDate(LocalDate.now().minusDays(2));
        request.setCheckOutDate(LocalDate.now().plusDays(2));

        assertThrows(InvalidDateRangeException.class, () ->
                bookingService.createBooking(request)
        );
    }

    @Test
    @DisplayName("Date Validation: Check-out date before check-in throws InvalidDateRangeException")
    void testCreateBooking_CheckOutBeforeCheckIn_ThrowsBadRequest() {
        BookingCreateRequest request = new BookingCreateRequest();
        request.setCheckInDate(LocalDate.now().plusDays(5));
        request.setCheckOutDate(LocalDate.now().plusDays(3));

        assertThrows(InvalidDateRangeException.class, () ->
                bookingService.createBooking(request)
        );
    }

    @Test
    @DisplayName("Room Validation: Room in MAINTENANCE status cannot be reserved")
    void testCreateBooking_MaintenanceRoom_ThrowsConflict() {
        sampleRoom.setStatus("MAINTENANCE");

        BookingCreateRequest request = new BookingCreateRequest();
        request.setPropertyId(1L);
        request.setRoomId(101L);
        request.setRoomTypeId(1L);
        request.setCheckInDate(LocalDate.now().plusDays(5));
        request.setCheckOutDate(LocalDate.now().plusDays(8));

        when(roomServiceClient.getPropertyById(1L)).thenReturn(sampleProperty);
        when(roomServiceClient.getRoomById(101L)).thenReturn(sampleRoom);

        BookingConflictException ex = assertThrows(BookingConflictException.class, () ->
                bookingService.createBooking(request)
        );

        assertTrue(ex.getMessage().contains("MAINTENANCE"));
    }

    @Test
    @DisplayName("Cancellation: Soft cancellation transitions status to CANCELLED and saves reason")
    void testCancelBooking_Success() {
        Booking existing = new Booking();
        existing.setId(55L);
        existing.setBookingReference("SL-2026-CANCEL-ME");
        existing.setRoomId(101L);
        existing.setRoomTypeId(1L);
        existing.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepository.findById(55L)).thenReturn(Optional.of(existing));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        BookingResponseDto result = bookingService.cancelBooking(55L, "Flight rescheduled");

        assertEquals(BookingStatus.CANCELLED, result.getStatus());
        assertEquals("Flight rescheduled", result.getCancellationReason());
        verify(bookingRepository, times(1)).save(existing);
    }

    @Test
    @DisplayName("Cancellation: Attempting to cancel already cancelled booking throws BookingConflictException")
    void testCancelBooking_AlreadyCancelled_ThrowsConflict() {
        Booking existing = new Booking();
        existing.setId(55L);
        existing.setBookingReference("SL-2026-ALREADY-CANCELLED");
        existing.setStatus(BookingStatus.CANCELLED);

        when(bookingRepository.findById(55L)).thenReturn(Optional.of(existing));

        assertThrows(BookingConflictException.class, () ->
                bookingService.cancelBooking(55L, "Reason")
        );
    }

    @Test
    @DisplayName("Dynamic Availability: Excludes rooms with overlapping active bookings")
    void testGetAvailableRooms_ExcludesBookedRooms() {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = LocalDate.now().plusDays(15);

        RoomClientDto room1 = new RoomClientDto();
        room1.setId(101L);
        room1.setRoomNumber("101");
        room1.setStatus("ACTIVE");
        room1.setRoomTypeId(1L);

        RoomClientDto room2 = new RoomClientDto();
        room2.setId(102L);
        room2.setRoomNumber("102");
        room2.setStatus("ACTIVE");
        room2.setRoomTypeId(1L);

        when(roomServiceClient.getRoomsByProperty(1L, "ACTIVE")).thenReturn(List.of(room1, room2));
        // Room 101 has active booking in this window; Room 102 does not
        when(bookingRepository.findBookedRoomIdsForPropertyAndDates(eq(1L), eq(checkIn), eq(checkOut), anyCollection()))
                .thenReturn(List.of(101L));
        when(roomServiceClient.getRoomTypeById(1L)).thenReturn(sampleRoomType);

        List<AvailableRoomDto> available = bookingService.getAvailableRooms(1L, checkIn, checkOut);

        assertEquals(1, available.size());
        assertEquals(102L, available.get(0).getRoomId());
        assertEquals("102", available.get(0).getRoomNumber());
    }
}
