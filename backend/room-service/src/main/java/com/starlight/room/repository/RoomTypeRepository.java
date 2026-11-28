package com.starlight.room.repository;

import com.starlight.room.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {

    List<RoomType> findByPropertyId(Long propertyId);

    List<RoomType> findByPropertyIdAndActiveTrue(Long propertyId);

    Optional<RoomType> findByPropertyIdAndCode(Long propertyId, String code);

    boolean existsByPropertyIdAndCode(Long propertyId, String code);
}
