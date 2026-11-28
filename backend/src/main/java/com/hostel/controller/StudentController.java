
package com.hostel.controller;

import com.hostel.dto.Dtos.StudentRequest;
import com.hostel.dto.Dtos.StudentResponse;

import com.hostel.service.StudentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService svc;


    // =========================================
    // 1. CREATE STUDENT
    // POST /api/students
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse create(
            @Valid @RequestBody StudentRequest request
    ) {

        return svc.createResponse(request);
    }


    // =========================================
    // 2. LIST STUDENTS WITH SEARCH AND PAGINATION
    // GET /api/students
    // =========================================

    @GetMapping
    public Page<StudentResponse> list(

            @RequestParam(required = false)
            String search,

            @PageableDefault(
                    size = 10,
                    sort = "name"
            )
            Pageable pageable

    ) {

        return svc.listResponses(search, pageable);
    }


    // =========================================
    // 3. GET STUDENT BY ID
    // GET /api/students/{id}
    // =========================================

    @GetMapping("/{id}")
    public StudentResponse get(
            @PathVariable Long id
    ) {

        return svc.getResponse(id);
    }


    // =========================================
    // 4. UPDATE STUDENT
    // PUT /api/students/{id}
    // =========================================

    @PutMapping("/{id}")
    public StudentResponse update(

            @PathVariable Long id,

            @Valid @RequestBody StudentRequest request

    ) {

        return svc.updateResponse(id, request);
    }


    // =========================================
    // 5. DEACTIVATE STUDENT
    // DELETE /api/students/{id}
    // =========================================

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(
            @PathVariable Long id
    ) {

        svc.deactivate(id);
    }

}
