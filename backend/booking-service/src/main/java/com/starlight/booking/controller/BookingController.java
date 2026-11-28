package com.starlight.booking.controller;

import com.starlight.booking.dto.BookingCreateRequest;
import com.starlight.booking.dto.BookingResponseDto;
import com.starlight.booking.exception.ForbiddenAccessException;
import com.starlight.booking.security.UserContext;
import com.starlight.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponseDto> createBooking(@Valid @RequestBody BookingCreateRequest request) {
        if (UserContext.isGuest()) {
            if (request.getUserId() != null && !request.getUserId().equals(UserContext.getUserId())) {
                throw new ForbiddenAccessException("Guests can only create reservations for their own user profile");
            }
            request.setUserId(UserContext.getUserId());
        } else if (request.getUserId() == null && UserContext.hasUser()) {
            request.setUserId(UserContext.getUserId());
        }
        BookingResponseDto created = bookingService.createBooking(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponseDto> getBookingById(@PathVariable Long id) {
        BookingResponseDto booking = bookingService.getBookingById(id);
        if (UserContext.isGuest() && !booking.getUserId().equals(UserContext.getUserId())) {
            throw new ForbiddenAccessException("Access denied: You do not own this reservation");
        }
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/reference/{reference}")
    public ResponseEntity<BookingResponseDto> getBookingByReference(@PathVariable String reference) {
        BookingResponseDto booking = bookingService.getBookingByReference(reference);
        if (UserContext.isGuest() && !booking.getUserId().equals(UserContext.getUserId())) {
            throw new ForbiddenAccessException("Access denied: You do not own this reservation");
        }
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BookingResponseDto>> getBookingsByUserId(@PathVariable Long userId) {
        if (UserContext.isGuest() && !userId.equals(UserContext.getUserId())) {
            throw new ForbiddenAccessException("Access denied: Guests can only view their own reservations");
        }
        return ResponseEntity.ok(bookingService.getBookingsByUserId(userId));
    }

    @GetMapping
    public ResponseEntity<List<BookingResponseDto>> getAllBookings() {
        if (UserContext.isGuest()) {
            throw new ForbiddenAccessException("Access denied: Staff or Administrator privileges required to list all bookings");
        }
        return ResponseEntity.ok(bookingService.getAllBookings());
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponseDto> cancelBooking(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {
        BookingResponseDto existing = bookingService.getBookingById(id);
        if (UserContext.isGuest() && !existing.getUserId().equals(UserContext.getUserId())) {
            throw new ForbiddenAccessException("Access denied: You cannot cancel a reservation belonging to another user");
        }
        return ResponseEntity.ok(bookingService.cancelBooking(id, reason));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingResponseDto> cancelBookingPut(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {
        BookingResponseDto existing = bookingService.getBookingById(id);
        if (UserContext.isGuest() && !existing.getUserId().equals(UserContext.getUserId())) {
            throw new ForbiddenAccessException("Access denied: You cannot cancel a reservation belonging to another user");
        }
        return ResponseEntity.ok(bookingService.cancelBooking(id, reason));
    }
}
