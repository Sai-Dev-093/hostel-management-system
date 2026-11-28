
package com.hostel.controller;

import com.hostel.dto.Dtos.ComplaintRequest;
import com.hostel.dto.Dtos.ComplaintResponse;

import com.hostel.entity.Complaint;

import com.hostel.service.ComplaintService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService svc;

    // =========================================
    // 1. SUBMIT COMPLAINT
    // STUDENT ONLY
    // POST /api/complaints
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintResponse submit(
            @Valid @RequestBody ComplaintRequest request,
            Principal principal
    ) {

        return svc.submit(
                principal.getName(),
                request
        );
    }

    // =========================================
    // 2. GET ALL COMPLAINTS
    // ADMIN / WARDEN
    // GET /api/complaints
    // =========================================

    @GetMapping
    public List<ComplaintResponse> list(
            @RequestParam(required = false)
            Complaint.Status status
    ) {

        return svc.list(status);
    }

    // =========================================
    // 3. UPDATE COMPLAINT STATUS
    // ADMIN / WARDEN
    // PATCH /api/complaints/{id}/status
    // =========================================

    @PatchMapping("/{id}/status")
    public ComplaintResponse updateStatus(
            @PathVariable Long id,
            @RequestParam Complaint.Status status
    ) {

        return svc.updateStatus(id, status);
    }
}
