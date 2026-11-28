
package com.hostel.controller;

import com.hostel.dto.Dtos.AttendanceRequest;
import com.hostel.dto.Dtos.AttendanceResponse;

import com.hostel.service.AttendanceService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService svc;


    // =========================================
    // 1. MARK ATTENDANCE
    // POST /api/attendance
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse mark(
            @Valid @RequestBody AttendanceRequest request
    ) {

        return svc.mark(request);
    }


    // =========================================
    // 2. GET ATTENDANCE BY DATE
    // GET /api/attendance?date=2026-11-28
    // =========================================

    @GetMapping
    public List<AttendanceResponse> byDate(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date

    ) {

        return svc.byDate(date);
    }

}
