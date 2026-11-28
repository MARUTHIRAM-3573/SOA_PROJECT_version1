package com.starlight.booking.repository;

import com.starlight.booking.entity.Booking;
import com.starlight.booking.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingReference(String bookingReference);

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Booking> findByPropertyIdOrderByCreatedAtDesc(Long propertyId);

    @Query("SELECT b FROM Booking b WHERE b.roomId = :roomId " +
           "AND b.status IN :activeStatuses " +
           "AND b.checkInDate < :checkOutDate " +
           "AND b.checkOutDate > :checkInDate")
    List<Booking> findOverlappingBookings(
            @Param("roomId") Long roomId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses
    );

    @Query("SELECT DISTINCT b.roomId FROM Booking b WHERE b.propertyId = :propertyId " +
           "AND b.status IN :activeStatuses " +
           "AND b.checkInDate < :checkOutDate " +
           "AND b.checkOutDate > :checkInDate")
    List<Long> findBookedRoomIdsForPropertyAndDates(
            @Param("propertyId") Long propertyId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses
    );

    @Query(value = "SELECT pg_advisory_xact_lock(:roomId)", nativeQuery = true)
    Boolean acquireRoomAdvisoryLock(@Param("roomId") Long roomId);

    boolean existsByBookingReference(String bookingReference);
}

