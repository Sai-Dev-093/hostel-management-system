
package com.hostel.config;

import com.hostel.entity.Role;
import com.hostel.entity.User;
import com.hostel.repository.UserRepository;
import com.hostel.security.PasswordPolicy;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

@Configuration
@Slf4j
public class DataInitializer {

    @Bean
    public CommandLineRunner seed(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin-password}") String adminPassword
    ) {

        return args -> {

            // Ensure an admin password is configured
            if (!StringUtils.hasText(adminPassword)) {
                throw new IllegalStateException(
                        "Admin password must be configured"
                );
            }

            // Create default ADMIN only if one does not exist
            if (!users.existsByUsername("admin")) {

                // Validate password only when creating the account
                try {
                    PasswordPolicy.validate(adminPassword);
                } catch (IllegalArgumentException ex) {
                    throw new IllegalStateException(
                            "Default admin password does not meet security policy: "
                                    + ex.getMessage()
                    );
                }

                User admin = new User(
                        null,
                        "admin",
                        passwordEncoder.encode(adminPassword),
                        Role.ADMIN,
                        true
                );

                users.save(admin);

                log.info("Default admin account created successfully.");

            } else {

                log.info("Default admin account already exists.");
            }
        };
    }
}
