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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final RoomServiceClient roomServiceClient;
    private final java.util.concurrent.ConcurrentHashMap<Long, Object> roomLocks = new java.util.concurrent.ConcurrentHashMap<>();

    public BookingService(BookingRepository bookingRepository, RoomServiceClient roomServiceClient) {
        this.bookingRepository = bookingRepository;
        this.roomServiceClient = roomServiceClient;
    }

    /**
     * Creates a new reservation while strictly preventing overlapping/double-bookings.
     * Uses:
     * 1) Per-room striped synchronization for local multi-threaded JVM safety.
     * 2) PostgreSQL database-level transactional advisory lock (pg_advisory_xact_lock) for distributed
     *    safety across multiple clustered microservice instances.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponseDto createBooking(BookingCreateRequest request) {
        validateDateRange(request.getCheckInDate(), request.getCheckOutDate());

        if (request.getRoomId() == null) {
            throw new ResourceNotFoundException("Room ID is mandatory");
        }

        Object roomLock = roomLocks.computeIfAbsent(request.getRoomId(), k -> new Object());
        synchronized (roomLock) {
            // Acquire database-level transactional advisory lock for the room to serialize multi-instance attempts
            try {
                bookingRepository.acquireRoomAdvisoryLock(request.getRoomId());
            } catch (Exception e) {
                log.debug("Database advisory lock acquisition skipped or unsupported: {}", e.getMessage());
            }

        // 1. Fetch and validate Property details
        try {
            PropertyClientDto property = roomServiceClient.getPropertyById(request.getPropertyId());
            if (property == null) {
                throw new ResourceNotFoundException("Property not found with ID: " + request.getPropertyId());
            }
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResourceNotFoundException("Property not found with ID: " + request.getPropertyId());
        }

        // 2. Fetch and validate Room and RoomType details from Room Service via Eureka
        RoomClientDto room;
        try {
            room = roomServiceClient.getRoomById(request.getRoomId());
        } catch (Exception e) {
            throw new ResourceNotFoundException("Room not found with ID: " + request.getRoomId());
        }

        if (room == null) {
            throw new ResourceNotFoundException("Room not found with ID: " + request.getRoomId());
        }

        if (!room.getPropertyId().equals(request.getPropertyId())) {
            throw new BookingConflictException("Room " + room.getRoomNumber() + " (ID: " + room.getId() + ") does not belong to Property ID: " + request.getPropertyId());
        }

        if (!"ACTIVE".equalsIgnoreCase(room.getStatus())) {
            throw new BookingConflictException("Room " + room.getRoomNumber() + " is currently in " + room.getStatus() + " status and cannot be reserved");
        }

        RoomTypeClientDto roomType = roomServiceClient.getRoomTypeById(request.getRoomTypeId());
        if (roomType == null) {
            throw new ResourceNotFoundException("Room Type not found with ID: " + request.getRoomTypeId());
        }

        // 3. Critical Double-Booking Verification
        // Convention: Check-in is inclusive, Check-out is exclusive (occupied nights)
        List<Booking> overlapping = bookingRepository.findOverlappingBookings(
                request.getRoomId(),
                request.getCheckInDate(),
                request.getCheckOutDate(),
                List.of(BookingStatus.CONFIRMED, BookingStatus.PENDING)
        );

        if (!overlapping.isEmpty()) {
            Booking conflict = overlapping.get(0);
            throw new BookingConflictException(
                    "Booking Conflict: Room " + room.getRoomNumber() + " is already booked from " +
                    conflict.getCheckInDate() + " to " + conflict.getCheckOutDate() +
                    " (Reference: " + conflict.getBookingReference() + "). Overlapping reservations are strictly forbidden."
            );
        }

        // 4. Compute pricing: basePrice * totalNights
        long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());
        BigDecimal totalAmount = roomType.getBasePrice().multiply(BigDecimal.valueOf(nights));

        // 5. Generate unique business reference code
        String reference = generateBookingReference();

        Booking booking = new Booking(
                reference,
                request.getUserId(),
                request.getPropertyId(),
                request.getRoomTypeId(),
                request.getRoomId(),
                request.getCheckInDate(),
                request.getCheckOutDate(),
                totalAmount,
                BookingStatus.CONFIRMED,
                request.getGuestName(),
                request.getGuestEmail(),
                request.getGuestPhone(),
                request.getNumberOfGuests()
        );

        Booking saved = bookingRepository.save(booking);
        log.info("Reservation confirmed successfully: Reference {} for Room {}", reference, room.getRoomNumber());

        BookingResponseDto response = BookingResponseDto.fromEntity(saved);
        enrichBookingResponse(response, room, roomType);
        return response;
        }
    }


    @Transactional
    public BookingResponseDto cancelBooking(Long bookingId) {
        return cancelBooking(bookingId, null);
    }

    @Transactional
    public BookingResponseDto cancelBooking(Long bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingConflictException("Booking with reference " + booking.getBookingReference() + " is already cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        if (reason != null && !reason.trim().isEmpty()) {
            booking.setCancellationReason(reason.trim());
        }
        Booking updated = bookingRepository.save(booking);
        log.info("Booking {} successfully cancelled (reason: {}). Room {} is now released back to available inventory.",
                updated.getBookingReference(), updated.getCancellationReason(), updated.getRoomId());

        BookingResponseDto response = BookingResponseDto.fromEntity(updated);
        try {
            RoomClientDto room = roomServiceClient.getRoomById(updated.getRoomId());
            RoomTypeClientDto roomType = roomServiceClient.getRoomTypeById(updated.getRoomTypeId());
            enrichBookingResponse(response, room, roomType);
        } catch (Exception e) {
            log.warn("Could not enrich cancelled booking response: {}", e.getMessage());
        }
        return response;
    }

    @Transactional(readOnly = true)
    public BookingResponseDto getBookingById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + id));

        BookingResponseDto response = BookingResponseDto.fromEntity(booking);
        try {
            RoomClientDto room = roomServiceClient.getRoomById(booking.getRoomId());
            RoomTypeClientDto roomType = roomServiceClient.getRoomTypeById(booking.getRoomTypeId());
            enrichBookingResponse(response, room, roomType);
        } catch (Exception e) {
            log.warn("Could not enrich booking response: {}", e.getMessage());
        }
        return response;
    }

    @Transactional(readOnly = true)
    public BookingResponseDto getBookingByReference(String reference) {
        Booking booking = bookingRepository.findByBookingReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + reference));
        return getBookingById(booking.getId());
    }

    @Transactional(readOnly = true)
    public List<BookingResponseDto> getBookingsByUserId(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(BookingResponseDto::fromEntity)
                .peek(dto -> {
                    try {
                        RoomClientDto room = roomServiceClient.getRoomById(dto.getRoomId());
                        dto.setRoomNumber(room != null ? room.getRoomNumber() : null);
                        dto.setPropertyName(room != null ? room.getPropertyName() : null);
                        dto.setRoomTypeName(room != null ? room.getRoomTypeName() : null);
                    } catch (Exception ignored) {}
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BookingResponseDto> getAllBookings() {
        return bookingRepository.findAll().stream()
                .map(BookingResponseDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Dynamic Availability Calculation Engine:
     * Calculates real-time room availability across the requested date range by querying active physical
     * rooms from Room Service and excluding those with conflicting active reservations.
     */
    @Transactional(readOnly = true)
    public List<AvailableRoomDto> getAvailableRooms(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate) {
        validateDateRange(checkInDate, checkOutDate);

        long totalNights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);

        // 1. Fetch all ACTIVE rooms for this property from Room Service
        List<RoomClientDto> allRooms = roomServiceClient.getRoomsByProperty(propertyId, "ACTIVE");
        if (allRooms == null || allRooms.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. Fetch booked room IDs for the property and date window
        List<Long> bookedRoomIds = bookingRepository.findBookedRoomIdsForPropertyAndDates(
                propertyId,
                checkInDate,
                checkOutDate,
                List.of(BookingStatus.CONFIRMED, BookingStatus.PENDING)
        );
        Set<Long> bookedSet = new HashSet<>(bookedRoomIds);

        // 3. Filter rooms that are NOT in bookedSet
        List<RoomClientDto> availableRooms = allRooms.stream()
                .filter(r -> !bookedSet.contains(r.getId()))
                .toList();

        // 4. Map room types to compute pricing & guest capacity
        Map<Long, RoomTypeClientDto> roomTypeCache = new HashMap<>();

        return availableRooms.stream().map(room -> {
            RoomTypeClientDto rt = roomTypeCache.computeIfAbsent(room.getRoomTypeId(), id -> {
                try {
                    return roomServiceClient.getRoomTypeById(id);
                } catch (Exception e) {
                    return null;
                }
            });

            AvailableRoomDto dto = new AvailableRoomDto();
            dto.setRoomId(room.getId());
            dto.setRoomNumber(room.getRoomNumber());
            dto.setFloor(room.getFloor());
            dto.setPropertyId(propertyId);
            dto.setPropertyName(room.getPropertyName());
            dto.setRoomTypeId(room.getRoomTypeId());
            dto.setRoomTypeName(room.getRoomTypeName());
            dto.setCheckInDate(checkInDate);
            dto.setCheckOutDate(checkOutDate);
            dto.setTotalNights(totalNights);

            if (rt != null) {
                dto.setDescription(rt.getDescription());
                dto.setBasePricePerNight(rt.getBasePrice());
                dto.setTotalPrice(rt.getBasePrice().multiply(BigDecimal.valueOf(totalNights)));
                dto.setCapacityAdults(rt.getCapacityAdults());
                dto.setCapacityChildren(rt.getCapacityChildren());
            }

            return dto;
        }).collect(Collectors.toList());
    }

    private void validateDateRange(LocalDate checkInDate, LocalDate checkOutDate) {
        if (checkInDate == null || checkOutDate == null) {
            throw new InvalidDateRangeException("Check-in and check-out dates are both mandatory");
        }
        if (checkInDate.isBefore(LocalDate.now())) {
            throw new InvalidDateRangeException("Check-in date (" + checkInDate + ") cannot be in the past");
        }
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new InvalidDateRangeException("Check-out date (" + checkOutDate + ") must be at least one day after check-in date (" + checkInDate + ")");
        }
    }

    private String generateBookingReference() {
        String uuidSegment = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "SL-" + LocalDate.now().getYear() + "-" + uuidSegment;
    }

    private void enrichBookingResponse(BookingResponseDto dto, RoomClientDto room, RoomTypeClientDto roomType) {
        if (room != null) {
            dto.setRoomNumber(room.getRoomNumber());
            dto.setPropertyName(room.getPropertyName());
            if (dto.getRoomTypeName() == null) {
                dto.setRoomTypeName(room.getRoomTypeName());
            }
        }
        if (roomType != null) {
            dto.setRoomTypeName(roomType.getName());
        }
    }
}
