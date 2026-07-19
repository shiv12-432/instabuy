package com.instabuy.oms.config;

import com.instabuy.oms.entity.User;
import com.instabuy.oms.enums.UserRole;
import com.instabuy.oms.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Runs on application startup to seed the admin user.
 */
@Slf4j
@Component
public class DataInitializer {

    private final UserRepository userRepository;
    private static final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${app.admin.login-id}")
    private String adminLoginId;

    @Value("${app.admin.name}")
    private String adminName;

    @Value("${app.admin.default-password}")
    private String adminDefaultPassword;

    public DataInitializer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Triggers all initialization tasks once the application is ready. */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void init() {
        seedAdminUser();
    }

    /** Ensures a default admin user exists, creating or updating it as needed. */
    private void seedAdminUser() {
        User admin = userRepository.findByEmail(adminLoginId).orElse(new User());
        admin.setEmail(adminLoginId);
        admin.setName(adminName);
        admin.setRole(UserRole.ADMIN);
        admin.setPassword(passwordEncoder.encode(adminDefaultPassword));
        userRepository.save(admin);
        log.info("Admin user seeded with login-id: {}", adminLoginId);
    }
}
