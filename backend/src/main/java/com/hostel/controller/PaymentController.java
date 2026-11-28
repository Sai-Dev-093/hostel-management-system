
package com.hostel.controller;

import com.hostel.dto.Dtos.PaymentRequest;
import com.hostel.dto.Dtos.PaymentResponse;

import com.hostel.entity.Payment;

import com.hostel.service.PaymentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService svc;

    // =========================================
    // 1. CREATE PAYMENT
    // POST /api/payments
    // ADMIN / WARDEN
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(
            @Valid @RequestBody PaymentRequest request
    ) {

        return svc.create(request);
    }

    // =========================================
    // 2. GET ALL PAYMENTS
    // GET /api/payments
    // ADMIN / WARDEN
    // =========================================

    @GetMapping
    public List<PaymentResponse> list(
            @RequestParam(required = false)
            Payment.Status status
    ) {

        return svc.list(status);
    }

    // =========================================
    // 3. MARK PAYMENT AS PAID
    // PATCH /api/payments/{id}/pay
    // ADMIN / WARDEN
    // =========================================

    @PatchMapping("/{id}/pay")
    public PaymentResponse markPaid(
            @PathVariable Long id
    ) {

        return svc.markPaid(id);
    }
}
