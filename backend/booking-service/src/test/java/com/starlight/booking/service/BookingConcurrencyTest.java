package com.starlight.booking.service;

import com.starlight.booking.client.PropertyClientDto;
import com.starlight.booking.client.RoomClientDto;
import com.starlight.booking.client.RoomServiceClient;
import com.starlight.booking.client.RoomTypeClientDto;
import com.starlight.booking.dto.BookingCreateRequest;
import com.starlight.booking.dto.BookingResponseDto;
import com.starlight.booking.entity.Booking;
import com.starlight.booking.entity.BookingStatus;
import com.starlight.booking.exception.BookingConflictException;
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
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingConcurrencyTest {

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
        sampleProperty.setName("Starlight Grand Resort");

        sampleRoom = new RoomClientDto();
        sampleRoom.setId(201L);
        sampleRoom.setPropertyId(1L);
        sampleRoom.setRoomTypeId(1L);
        sampleRoom.setRoomNumber("201");
        sampleRoom.setStatus("ACTIVE");

        sampleRoomType = new RoomTypeClientDto();
        sampleRoomType.setId(1L);
        sampleRoomType.setName("Presidential Suite");
        sampleRoomType.setBasePrice(new BigDecimal("350.00"));
        sampleRoomType.setCapacityAdults(2);
        sampleRoomType.setCapacityChildren(2);

        lenient().when(roomServiceClient.getPropertyById(1L)).thenReturn(sampleProperty);
        lenient().when(roomServiceClient.getRoomById(201L)).thenReturn(sampleRoom);
        lenient().when(roomServiceClient.getRoomTypeById(1L)).thenReturn(sampleRoomType);
    }

    @Test
    @DisplayName("Concurrent booking requests for the same room serialize and prevent double booking")
    void testConcurrentBookings_OnlyOneSucceeds() throws InterruptedException {
        int threadCount = 4;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        // Simulate stateful repository: first reservation reserves the room, subsequent findOverlappingBookings sees conflict
        List<Booking> committedBookings = Collections.synchronizedList(new ArrayList<>());

        when(bookingRepository.findOverlappingBookings(eq(201L), any(), any(), any()))
                .thenAnswer(invocation -> {
                    synchronized (committedBookings) {
                        return new ArrayList<>(committedBookings);
                    }
                });

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> {
                    Booking b = invocation.getArgument(0);
                    b.setId(ThreadLocalRandom.current().nextLong(1000, 9999));
                    b.setStatus(BookingStatus.CONFIRMED);
                    synchronized (committedBookings) {
                        committedBookings.add(b);
                    }
                    return b;
                });

        for (int i = 0; i < threadCount; i++) {
            final long userId = 100L + i;
            executor.submit(() -> {
                try {
                    startLatch.await(); // Guarantee true simultaneous execution
                    BookingCreateRequest request = new BookingCreateRequest();
                    request.setUserId(userId);
                    request.setPropertyId(1L);
                    request.setRoomId(201L);
                    request.setRoomTypeId(1L);
                    request.setCheckInDate(LocalDate.now().plusDays(5));
                    request.setCheckOutDate(LocalDate.now().plusDays(10));
                    request.setNumberOfGuests(2);

                    BookingResponseDto res = bookingService.createBooking(request);
                    if (res != null) {
                        successCount.incrementAndGet();
                    }
                } catch (BookingConflictException e) {
                    conflictCount.incrementAndGet();
                } catch (Exception e) {
                    // unexpected
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown(); // Fire all threads concurrently
        boolean finished = doneLatch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertTrue(finished, "All concurrent booking attempts must complete within timeout");
        assertEquals(1, successCount.get(), "Exactly one concurrent booking request must succeed for conflicting dates");
        assertEquals(threadCount - 1, conflictCount.get(), "All other concurrent requests must be rejected with conflict");
    }
}
