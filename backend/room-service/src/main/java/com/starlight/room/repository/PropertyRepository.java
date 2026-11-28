package com.starlight.room.repository;

import com.starlight.room.entity.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PropertyRepository extends JpaRepository<Property, Long> {

    Optional<Property> findByCode(String code);

    boolean existsByCode(String code);

    List<Property> findByActiveTrue();
}
