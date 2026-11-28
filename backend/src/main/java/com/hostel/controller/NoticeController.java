
package com.hostel.controller;

import com.hostel.entity.Notice;
import com.hostel.service.NoticeService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService svc;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Notice post(
            @Valid @RequestBody Notice notice,
            Principal principal
    ) {
        return svc.post(notice, principal.getName());
    }

    @GetMapping
    public List<Notice> all() {
        return svc.all();
    }
}
