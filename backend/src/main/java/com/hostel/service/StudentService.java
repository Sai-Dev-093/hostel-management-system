
package com.hostel.service;

import com.hostel.dto.Dtos.StudentRequest;
import com.hostel.dto.Dtos.StudentResponse;
import com.hostel.dto.Dtos.RoomSummaryResponse;

import com.hostel.entity.Role;
import com.hostel.entity.Student;
import com.hostel.entity.User;

import com.hostel.exception.ApiException;

import com.hostel.repository.StudentRepository;
import com.hostel.repository.UserRepository;

import com.hostel.security.PasswordPolicy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentService {

    private final StudentRepository students;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final RoomService rooms;

    // =========================================
    // 1. CREATE STUDENT
    // =========================================

    @Transactional
    public Student create(StudentRequest request) {

        if (request == null) {
            throw ApiException.bad(
                    "Student details are required"
            );
        }

        // Validate required fields
        if (!StringUtils.hasText(request.name())
                || !StringUtils.hasText(request.email())
                || !StringUtils.hasText(request.phone())
                || !StringUtils.hasText(request.password())) {

            throw ApiException.bad(
                    "Name, email, phone and password are required"
            );
        }

        // Validate strong password
        try {
            PasswordPolicy.validate(request.password());
        } catch (IllegalArgumentException ex) {
            throw ApiException.bad(ex.getMessage());
        }

        String email = request.email()
                .trim()
                .toLowerCase();

        String phone = normalizePhone(request.phone());

        // Check duplicate username or email
        if (users.existsByUsername(email)
                || students.existsByEmail(email)) {

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        // Create linked USER account
        User user = new User(
                null,
                email,
                encoder.encode(request.password()),
                Role.STUDENT,
                true
        );

        User savedUser = users.save(user);

        // Create STUDENT profile
        Student student = new Student();

        student.setName(request.name().trim());
        student.setEmail(email);
        student.setPhone(phone);

        student.setCourse(
                request.course() == null
                        ? null
                        : request.course().trim()
        );

        student.setUser(savedUser);
        student.setActive(true);

        Student savedStudent = students.save(student);

        log.info(
                "Student created: {}",
                savedStudent.getEmail()
        );

        return savedStudent;
    }

    // =========================================
    // 2. CREATE STUDENT RESPONSE
    // =========================================

    @Transactional
    public StudentResponse createResponse(
            StudentRequest request
    ) {

        Student student = create(request);

        return toResponse(student);
    }

    // =========================================
    // 3. LIST STUDENTS
    // =========================================

    @Transactional(readOnly = true)
    public Page<Student> list(
            String query,
            Pageable pageable
    ) {

        return students.search(
                query == null ? "" : query.trim(),
                pageable
        );
    }

    // =========================================
    // 4. LIST STUDENT RESPONSES
    // =========================================

    @Transactional(readOnly = true)
    public Page<StudentResponse> listResponses(
            String query,
            Pageable pageable
    ) {

        return list(query, pageable)
                .map(this::toResponse);
    }

    // =========================================
    // 5. GET STUDENT BY ID
    // =========================================

    @Transactional(readOnly = true)
    public Student get(Long id) {

        return students.findById(id)
                .orElseThrow(() ->
                        ApiException.notFound("Student")
                );
    }

    // =========================================
    // 6. GET STUDENT RESPONSE BY ID
    // =========================================

    @Transactional(readOnly = true)
    public StudentResponse getResponse(Long id) {

        return toResponse(get(id));
    }

    // =========================================
    // 7. GET STUDENT BY USERNAME
    // =========================================

    @Transactional(readOnly = true)
    public Student byUsername(String username) {

        return students.findByUserUsername(username)
                .orElseThrow(() ->
                        ApiException.notFound("Student")
                );
    }

    // =========================================
    // 8. GET STUDENT RESPONSE BY USERNAME
    // =========================================

    @Transactional(readOnly = true)
    public StudentResponse byUsernameResponse(
            String username
    ) {

        return toResponse(byUsername(username));
    }

    // =========================================
    // 9. UPDATE STUDENT
    // =========================================

    @Transactional
    public Student update(
            Long id,
            StudentRequest request
    ) {

        if (request == null) {
            throw ApiException.bad(
                    "Student details are required"
            );
        }

        if (!StringUtils.hasText(request.name())) {
            throw ApiException.bad(
                    "Student name is required"
            );
        }

        // IMPORTANT:
        // Validate phone BEFORE accessing the database.
        String phone = normalizePhone(request.phone());

        Student student = get(id);

        if (!student.isActive()) {
            throw ApiException.bad(
                    "Inactive student cannot be updated"
            );
        }

        student.setName(request.name().trim());
        student.setPhone(phone);

        student.setCourse(
                request.course() == null
                        ? null
                        : request.course().trim()
        );

        // Email and linked username remain unchanged.
        // Password changes require a separate secured operation.

        Student updatedStudent = students.save(student);

        log.info("Student updated: {}", id);

        return updatedStudent;
    }

    // =========================================
    // 10. UPDATE STUDENT RESPONSE
    // =========================================

    @Transactional
    public StudentResponse updateResponse(
            Long id,
            StudentRequest request
    ) {

        Student updatedStudent = update(id, request);

        return toResponse(updatedStudent);
    }

    // =========================================
    // 11. DEACTIVATE STUDENT
    // =========================================

    @Transactional
    public void deactivate(Long id) {

        Student student = get(id);

        if (!student.isActive()) {
            throw ApiException.bad(
                    "Student is already inactive"
            );
        }

        // Vacate room before deactivating student
        if (student.getRoom() != null) {
            rooms.vacate(id);
        }

        student.setActive(false);

        // Deactivate linked USER account
        User user = student.getUser();

        if (user != null) {
            user.setActive(false);
            users.save(user);
        }

        students.save(student);

        log.info("Student deactivated: {}", id);
    }

    // =========================================
    // 12. CONVERT ENTITY TO RESPONSE DTO
    // =========================================

    private StudentResponse toResponse(Student student) {

        RoomSummaryResponse roomResponse = null;

        if (student.getRoom() != null) {

            roomResponse = new RoomSummaryResponse(
                    student.getRoom().getId(),
                    student.getRoom().getRoomNumber()
            );
        }

        return new StudentResponse(
                student.getId(),
                student.getName(),
                student.getEmail(),
                student.getPhone(),
                student.getCourse(),
                student.isActive(),
                roomResponse
        );
    }

    // =========================================
    // 13. NORMALIZE PHONE NUMBER
    // =========================================

    private String normalizePhone(String phone) {

        if (!StringUtils.hasText(phone)) {
            throw ApiException.bad(
                    "Phone number is required"
            );
        }

        String normalized = phone.trim();

        if (normalized.length() > 15) {
            throw ApiException.bad(
                    "Phone number cannot exceed 15 characters"
            );
        }

        return normalized;
    }
}
