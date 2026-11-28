package com.starlight.user.config;

import com.starlight.user.entity.Role;
import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            log.info("Seeding initial demo users for Starlight Stays...");

            // 1. Admin user
            User admin = new User(
                    "admin",
                    "admin@starlightstays.com",
                    passwordEncoder.encode("admin123"),
                    "System Administrator",
                    "+1-555-0100",
                    Role.ADMIN
            );
            userRepository.save(admin);

            // 2. Staff user
            User staff = new User(
                    "staff",
                    "staff@starlightstays.com",
                    passwordEncoder.encode("staff123"),
                    "Resort Desk Staff",
                    "+1-555-0101",
                    Role.STAFF
            );
            userRepository.save(staff);

            // 3. Demo Guest user
            User guest = new User(
                    "guest",
                    "guest@example.com",
                    passwordEncoder.encode("guest123"),
                    "Alice Walker (Guest)",
                    "+1-555-0102",
                    Role.GUEST
            );
            userRepository.save(guest);

            log.info("Demo users seeded: admin, staff, guest with passwords admin123, staff123, guest123");
        }
    }
}
