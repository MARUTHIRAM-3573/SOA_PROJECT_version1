package com.starlight.room.repository;

import com.starlight.room.entity.Room;
import com.starlight.room.entity.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByPropertyId(Long propertyId);

    List<Room> findByPropertyIdAndStatus(Long propertyId, RoomStatus status);

    List<Room> findByRoomTypeId(Long roomTypeId);

    List<Room> findByRoomTypeIdAndStatus(Long roomTypeId, RoomStatus status);

    Optional<Room> findByPropertyIdAndRoomNumber(Long propertyId, String roomNumber);

    boolean existsByPropertyIdAndRoomNumber(Long propertyId, String roomNumber);
}
