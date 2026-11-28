
package com.hostel.service;

import com.hostel.dto.Dtos.AuthResponse;
import com.hostel.dto.Dtos.LoginRequest;
import com.hostel.entity.Role;
import com.hostel.entity.User;
import com.hostel.exception.ApiException;
import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.PasswordPolicy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;

    // =========================================
    // LOGIN
    // =========================================

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        if (request == null
                || !StringUtils.hasText(request.username())
                || !StringUtils.hasText(request.password())) {

            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        User user = users.findByUsername(request.username().trim())

                .filter(User::isActive)

                .filter(u -> encoder.matches(
                        request.password(),
                        u.getPassword()
                ))

                .orElseThrow(() ->
                        new ApiException(
                                HttpStatus.UNAUTHORIZED,
                                "Invalid username or password"
                        )
                );

        // Generate JWT token
        String token = jwt.generate(
                user.getUsername(),
                user.getRole().name()
        );

        log.info(
                "Successful login for user: {}",
                user.getUsername()
        );

        return new AuthResponse(
                token,
                user.getRole().name(),
                user.getUsername()
        );
    }

    // =========================================
    // CREATE WARDEN
    // =========================================

    @Transactional
    public User createWarden(LoginRequest request) {

        if (request == null
                || !StringUtils.hasText(request.username())
                || !StringUtils.hasText(request.password())) {

            throw ApiException.bad(
                    "Username and password are required"
            );
        }

        String username = request.username().trim();

        // Validate password strength
        try {
            PasswordPolicy.validate(request.password());
        } catch (IllegalArgumentException ex) {
            throw ApiException.bad(ex.getMessage());
        }

        // Check duplicate username
        if (users.existsByUsername(username)) {

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Username already exists"
            );
        }

        // Create WARDEN account with encoded password
        User user = new User(
                null,
                username,
                encoder.encode(request.password()),
                Role.WARDEN,
                true
        );

        User savedUser = users.save(user);

        log.info(
                "Warden account created: {}",
                savedUser.getUsername()
        );

        return savedUser;
    }
}
