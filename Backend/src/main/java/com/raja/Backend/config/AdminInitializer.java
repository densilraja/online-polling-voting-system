package com.raja.Backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.raja.Backend.entity.Role;
import com.raja.Backend.entity.User;
import com.raja.Backend.repository.UserRepository;

@Configuration
public class AdminInitializer {

    private static final Logger log =
            LoggerFactory.getLogger(AdminInitializer.class);

    // Creates the first admin account on startup.
    // Credentials come from ADMIN_EMAIL / ADMIN_PASSWORD environment
    // variables; the password is never hard-coded or logged.
    @Bean
    CommandLineRunner createAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email}") String adminEmail,
            @Value("${app.admin.password}") String adminPassword) {

        return args -> {

            if (userRepository.findByEmail(adminEmail).isPresent()) {
                log.info("Admin account already exists.");
                return;
            }

            if (adminPassword == null || adminPassword.isBlank()) {
                log.warn("No admin account exists and ADMIN_PASSWORD is not set; "
                        + "skipping admin creation.");
                return;
            }

            User admin = new User();
            admin.setName("System Admin");
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            admin.setBlocked(false);

            userRepository.save(admin);

            log.info("Admin account created for {}", adminEmail);
        };
    }
}
