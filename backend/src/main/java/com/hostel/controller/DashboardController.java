
package com.hostel.controller;

import com.hostel.dto.Dtos.DashboardDto;
import com.hostel.service.DashboardService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService svc;

    @GetMapping
    public DashboardDto stats() {
        return svc.stats();
    }
}
