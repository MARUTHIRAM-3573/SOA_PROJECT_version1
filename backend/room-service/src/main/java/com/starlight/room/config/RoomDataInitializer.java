package com.starlight.room.config;

import com.starlight.room.entity.Property;
import com.starlight.room.entity.Room;
import com.starlight.room.entity.RoomStatus;
import com.starlight.room.entity.RoomType;
import com.starlight.room.repository.PropertyRepository;
import com.starlight.room.repository.RoomRepository;
import com.starlight.room.repository.RoomTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class RoomDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RoomDataInitializer.class);

    private final PropertyRepository propertyRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;

    public RoomDataInitializer(PropertyRepository propertyRepository, RoomTypeRepository roomTypeRepository, RoomRepository roomRepository) {
        this.propertyRepository = propertyRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public void run(String... args) {
        if (propertyRepository.count() == 0) {
            log.info("Seeding realistic hospitality demo data for Starlight Stays & Resorts...");

            // ==========================================
            // Property 1: Starlight Ocean Resort & Spa
            // ==========================================
            Property p1 = new Property(
                    "Starlight Ocean Resort & Spa",
                    "SL-OCEAN",
                    "A luxury 5-star beachfront retreat featuring private cabanas, coral reef diving, and gourmet coastal dining.",
                    "700 Ocean Drive, Wailea",
                    "Maui",
                    "Hawaii",
                    "United States",
                    "maui@starlightstays.com",
                    "+1-808-555-0199"
            );
            p1 = propertyRepository.save(p1);

            // P1 - Room Type 1: Deluxe Oceanfront Suite
            RoomType rt1_1 = new RoomType(
                    p1.getId(),
                    "Deluxe Oceanfront Suite",
                    "DOCN-01",
                    "Spacious 650 sq ft suite with floor-to-ceiling panoramic Pacific ocean views, king bed, and private jacuzzi terrace.",
                    new BigDecimal("350.00"),
                    2,
                    1
            );
            rt1_1 = roomTypeRepository.save(rt1_1);

            // Physical rooms for rt1_1
            roomRepository.save(new Room(p1.getId(), rt1_1.getId(), "101", 1, RoomStatus.ACTIVE));
            roomRepository.save(new Room(p1.getId(), rt1_1.getId(), "102", 1, RoomStatus.ACTIVE));
            roomRepository.save(new Room(p1.getId(), rt1_1.getId(), "103", 1, RoomStatus.ACTIVE));

            // P1 - Room Type 2: Presidential Overwater Villa
            RoomType rt1_2 = new RoomType(
                    p1.getId(),
                    "Presidential Overwater Villa",
                    "PVIL-02",
                    "Ultra-exclusive 1,400 sq ft overwater bungalow with direct ocean access, glass floor lounge, and dedicated butler.",
                    new BigDecimal("750.00"),
                    4,
                    2
            );
            rt1_2 = roomTypeRepository.save(rt1_2);

            // Physical rooms for rt1_2
            roomRepository.save(new Room(p1.getId(), rt1_2.getId(), "201", 2, RoomStatus.ACTIVE));
            roomRepository.save(new Room(p1.getId(), rt1_2.getId(), "202", 2, RoomStatus.ACTIVE));


            // ==========================================
            // Property 2: Starlight Alpine Mountain Lodge
            // ==========================================
            Property p2 = new Property(
                    "Starlight Alpine Mountain Lodge",
                    "SL-ALPN",
                    "Premier ski-in/ski-out sanctuary surrounded by snow-capped peaks, heated infinity pool, and rustic luxury suites.",
                    "1200 Highland Peak Way",
                    "Aspen",
                    "Colorado",
                    "United States",
                    "aspen@starlightstays.com",
                    "+1-970-555-0188"
            );
            p2 = propertyRepository.save(p2);

            // P2 - Room Type 1: Executive Alpine Chalet
            RoomType rt2_1 = new RoomType(
                    p2.getId(),
                    "Executive Alpine Chalet",
                    "EALP-01",
                    "Stone fireplace, reclaimed timber architecture, heated radiant floors, and magnificent pine forest scenery.",
                    new BigDecimal("280.00"),
                    2,
                    2
            );
            rt2_1 = roomTypeRepository.save(rt2_1);

            // Physical rooms for rt2_1
            roomRepository.save(new Room(p2.getId(), rt2_1.getId(), "101", 1, RoomStatus.ACTIVE));
            roomRepository.save(new Room(p2.getId(), rt2_1.getId(), "102", 1, RoomStatus.ACTIVE));

            // P2 - Room Type 2: Summit Panoramic Suite
            RoomType rt2_2 = new RoomType(
                    p2.getId(),
                    "Summit Panoramic Suite",
                    "SSUM-02",
                    "Top-floor corner suite with wrap-around balconies overlooking the Continental Divide.",
                    new BigDecimal("490.00"),
                    3,
                    1
            );
            rt2_2 = roomTypeRepository.save(rt2_2);

            // Physical rooms for rt2_2
            roomRepository.save(new Room(p2.getId(), rt2_2.getId(), "201", 2, RoomStatus.ACTIVE));
            roomRepository.save(new Room(p2.getId(), rt2_2.getId(), "202", 2, RoomStatus.ACTIVE));
            roomRepository.save(new Room(p2.getId(), rt2_2.getId(), "203", 2, RoomStatus.ACTIVE));

            log.info("Successfully seeded 2 properties, 4 room types, and 10 physical rooms!");
        }
    }
}
