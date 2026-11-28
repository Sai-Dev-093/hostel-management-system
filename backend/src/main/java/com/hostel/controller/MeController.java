
package com.hostel.controller;

import com.hostel.dto.Dtos.StudentResponse;
import com.hostel.dto.Dtos.ComplaintResponse;
import com.hostel.dto.Dtos.PaymentResponse;
import com.hostel.dto.Dtos.AttendanceResponse;

import com.hostel.service.StudentService;
import com.hostel.service.ComplaintService;
import com.hostel.service.PaymentService;
import com.hostel.service.AttendanceService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final StudentService students;
    private final ComplaintService complaints;
    private final PaymentService payments;
    private final AttendanceService attendance;


    // =========================================
    // 1. GET MY PROFILE
    // GET /api/me
    // =========================================

    @GetMapping
    public StudentResponse me(Principal principal) {

        return students.byUsernameResponse(
                principal.getName()
        );
    }


    // =========================================
    // 2. GET MY COMPLAINTS
    // GET /api/me/complaints
    // =========================================

    @GetMapping("/complaints")
    public List<ComplaintResponse> myComplaints(
            Principal principal
    ) {

        return complaints.mine(principal.getName());
    }


    // =========================================
    // 3. GET MY PAYMENTS
    // GET /api/me/payments
    // =========================================

    @GetMapping("/payments")
    public List<PaymentResponse> myPayments(
            Principal principal
    ) {

        return payments.mine(principal.getName());
    }


    // =========================================
    // 4. GET MY ATTENDANCE
    // GET /api/me/attendance
    // =========================================

    @GetMapping("/attendance")
    public List<AttendanceResponse> myAttendance(
            Principal principal
    ) {

        return attendance.mine(principal.getName());
    }

}
