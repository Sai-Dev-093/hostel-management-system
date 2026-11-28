
package com.hostel.controller;

import com.hostel.dto.Dtos.AuthResponse;
import com.hostel.dto.Dtos.LoginRequest;
import com.hostel.dto.Dtos.StudentRequest;
import com.hostel.dto.Dtos.UserResponse;

import com.hostel.entity.User;

import com.hostel.service.AuthService;
import com.hostel.service.StudentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    private final StudentService studentService;


    // =========================================
    // 1. STUDENT / STAFF LOGIN
    // POST /api/auth/login
    // =========================================

    @PostMapping("/auth/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request) {

        return authService.login(request);
    }


    // =========================================
    // 2. PUBLIC STUDENT REGISTRATION
    // POST /api/auth/register
    // =========================================

    @PostMapping("/auth/register")
    public ResponseEntity<Map<String, String>> register(
            @Valid @RequestBody StudentRequest request) {

        studentService.create(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "message",
                        "Registration successful. Please login."
                ));
    }


    // =========================================
    // 3. ADMIN CREATES WARDEN
    // POST /api/admin/wardens
    // =========================================

    @PostMapping("/admin/wardens")
    public UserResponse createWarden(
            @Valid @RequestBody LoginRequest request) {

        User user = authService.createWarden(request);

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getRole().name(),
                user.isActive()
        );
    }

}
