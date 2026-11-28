
package com.hostel.service;

import com.hostel.dto.Dtos.AttendanceRequest;
import com.hostel.dto.Dtos.AttendanceResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;

import com.hostel.entity.Attendance;
import com.hostel.entity.Student;

import com.hostel.exception.ApiException;

import com.hostel.repository.AttendanceRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    private final AttendanceRepository repository;
    private final StudentService students;


    // =========================================
    // 1. MARK ATTENDANCE
    // =========================================

    @Transactional
    public AttendanceResponse mark(AttendanceRequest request) {

        if (request == null || request.studentId() == null) {
            throw ApiException.bad("Student ID is required");
        }

        LocalDate date = request.date() == null
                ? LocalDate.now()
                : request.date();

        if (date.isAfter(LocalDate.now())) {
            throw ApiException.bad(
                    "Future attendance dates are not allowed"
            );
        }

        Student student = students.get(request.studentId());

        if (!student.isActive()) {
            throw ApiException.bad(
                    "Cannot mark attendance for an inactive student"
            );
        }

        Attendance attendance = repository
                .findByStudentIdAndDate(student.getId(), date)
                .orElseGet(Attendance::new);

        attendance.setStudent(student);
        attendance.setDate(date);
        attendance.setPresent(request.present());

        Attendance saved = repository.save(attendance);

        log.info(
                "Attendance marked for student {} on {}",
                student.getId(),
                date
        );

        return toResponse(saved);
    }


    // =========================================
    // 2. GET ATTENDANCE
    // No date = ALL RECORDS
    // Date supplied = RECORDS FOR THAT DATE
    // =========================================

    @Transactional(readOnly = true)
    public List<AttendanceResponse> byDate(LocalDate date) {

        List<Attendance> records = date == null
                ? repository.findAll()
                : repository.findByDate(date);

        return records.stream()
                .map(this::toResponse)
                .sorted(
                        Comparator.comparing(
                                AttendanceResponse::date
                        ).reversed()
                )
                .toList();
    }


    // =========================================
    // 3. GET STUDENT ATTENDANCE
    // =========================================

    @Transactional(readOnly = true)
    public List<AttendanceResponse> mine(String username) {

        Student student = students.byUsername(username);

        List<Attendance> records =
                repository.findByStudentId(student.getId());

        return records.stream()
                .map(this::toResponse)
                .sorted(
                        Comparator.comparing(
                                AttendanceResponse::date
                        ).reversed()
                )
                .toList();
    }


    // =========================================
    // 4. ENTITY TO DTO MAPPING
    // =========================================

    private AttendanceResponse toResponse(Attendance attendance) {

        Student student = attendance.getStudent();

        StudentSummaryResponse studentSummary = null;

        if (student != null) {
            studentSummary = new StudentSummaryResponse(
                    student.getId(),
                    student.getName()
            );
        }

        return new AttendanceResponse(
                attendance.getId(),
                studentSummary,
                attendance.getDate(),
                attendance.isPresent()
        );
    }

}
