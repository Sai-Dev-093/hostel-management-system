
package com.hostel.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class Dtos {

    private Dtos() {}

    // =========================================
    // 1. LOGIN REQUEST
    // =========================================

    public record LoginRequest(

            @NotBlank(message = "Username is required")
            String username,

            @NotBlank(message = "Password is required")
            String password

    ) {}

    // =========================================
    // 2. AUTHENTICATION RESPONSE
    // =========================================

    public record AuthResponse(
            String token,
            String role,
            String username
    ) {}

    // =========================================
    // 3. STUDENT CREATION / UPDATE REQUEST
    // =========================================

    public record StudentRequest(

            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name cannot exceed 100 characters")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email")
            @Size(max = 150, message = "Email cannot exceed 150 characters")
            String email,

            @NotBlank(message = "Phone number is required")
            @Size(max = 15, message = "Phone number cannot exceed 15 characters")
            String phone,

            @Size(max = 100, message = "Course cannot exceed 100 characters")
            String course,

            // PasswordPolicy validates this during account creation.
            // Password is not required when updating a student profile.
            String password

    ) {}

    // =========================================
    // 4. ROOM SUMMARY RESPONSE
    // =========================================

    public record RoomSummaryResponse(
            Long id,
            String roomNumber
    ) {}

    // =========================================
    // 5. STUDENT RESPONSE
    // =========================================

    public record StudentResponse(
            Long id,
            String name,
            String email,
            String phone,
            String course,
            boolean active,
            RoomSummaryResponse room
    ) {}

    // =========================================
    // 6. COMPLAINT REQUEST
    // =========================================

    public record ComplaintRequest(

            @NotBlank(message = "Complaint title is required")
            @Size(max = 150)
            String title,

            @NotBlank(message = "Complaint description is required")
            @Size(max = 1000)
            String description

    ) {}

    // =========================================
    // 7. STUDENT SUMMARY RESPONSE
    // =========================================

    public record StudentSummaryResponse(
            Long id,
            String name
    ) {}

    // =========================================
    // 8. COMPLAINT RESPONSE
    // =========================================

    public record ComplaintResponse(
            Long id,
            StudentSummaryResponse student,
            String title,
            String description,
            String status,
            LocalDateTime createdAt
    ) {}

    // =========================================
    // 9. PAYMENT REQUEST
    // =========================================

    public record PaymentRequest(

            @NotNull(message = "Student ID is required")
            @Positive
            Long studentId,

            @NotNull(message = "Amount is required")
            @DecimalMin(
                    value = "0.01",
                    message = "Amount must be greater than zero"
            )
            @Digits(integer = 8, fraction = 2)
            BigDecimal amount,

            @Size(max = 255)
            String description,

            @NotNull(message = "Due date is required")
            LocalDate dueDate

    ) {}

    // =========================================
    // 10. PAYMENT RESPONSE
    // =========================================

    public record PaymentResponse(
            Long id,
            StudentSummaryResponse student,
            BigDecimal amount,
            String description,
            LocalDate dueDate,
            String status,
            LocalDate paidDate
    ) {}

    // =========================================
    // 11. ATTENDANCE REQUEST
    // =========================================

    public record AttendanceRequest(

            @NotNull(message = "Student ID is required")
            @Positive
            Long studentId,

            @NotNull(message = "Attendance date is required")
            LocalDate date,

            boolean present

    ) {}

    // =========================================
    // 12. ATTENDANCE RESPONSE
    // =========================================

    public record AttendanceResponse(
            Long id,
            StudentSummaryResponse student,
            LocalDate date,
            boolean present
    ) {}

    // =========================================
    // 13. DASHBOARD RESPONSE
    // =========================================

    public record DashboardDto(
            long totalStudents,
            long totalRooms,
            long occupiedBeds,
            long availableBeds,
            long openComplaints,
            long pendingPayments
    ) {}

    // =========================================
    // 14. USER RESPONSE
    // =========================================

    public record UserResponse(
            Long id,
            String username,
            String role,
            boolean active
    ) {}

}
