
package com.hostel.service;

import com.hostel.dto.Dtos.ComplaintRequest;
import com.hostel.dto.Dtos.ComplaintResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;

import com.hostel.entity.Complaint;
import com.hostel.entity.Student;

import com.hostel.exception.ApiException;

import com.hostel.repository.ComplaintRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComplaintService {

    private final ComplaintRepository repository;
    private final StudentService students;


    // =========================================
    // 1. SUBMIT COMPLAINT
    // =========================================

    @Transactional
    public ComplaintResponse submit(
            String username,
            ComplaintRequest request
    ) {

        if (request == null
                || !StringUtils.hasText(request.title())
                || !StringUtils.hasText(request.description())) {

            throw ApiException.bad(
                    "Complaint title and description are required"
            );
        }

        Student student = students.byUsername(username);

        if (!student.isActive()) {

            throw ApiException.bad(
                    "Inactive students cannot submit complaints"
            );
        }

        Complaint complaint = new Complaint();

        complaint.setStudent(student);
        complaint.setTitle(request.title().trim());
        complaint.setDescription(request.description().trim());
        complaint.setStatus(Complaint.Status.OPEN);

        Complaint saved = repository.save(complaint);

        log.info(
                "Complaint submitted by student {}",
                username
        );

        return toResponse(saved);
    }


    // =========================================
    // 2. LIST ALL COMPLAINTS
    // =========================================

    @Transactional(readOnly = true)
    public List<ComplaintResponse> list(
            Complaint.Status status
    ) {

        List<Complaint> complaints = status == null
                ? repository.findAll()
                : repository.findByStatus(status);

        return complaints.stream()
                .map(this::toResponse)
                .toList();
    }


    // =========================================
    // 3. GET LOGGED-IN STUDENT COMPLAINTS
    // =========================================

    @Transactional(readOnly = true)
    public List<ComplaintResponse> mine(String username) {

        Student student = students.byUsername(username);

        List<Complaint> complaints =
                repository.findByStudentId(student.getId());

        return complaints.stream()
                .map(this::toResponse)
                .toList();
    }


    // =========================================
    // 4. UPDATE COMPLAINT STATUS
    // =========================================

    @Transactional
    public ComplaintResponse updateStatus(
            Long id,
            Complaint.Status status
    ) {

        if (status == null) {

            throw ApiException.bad(
                    "Complaint status is required"
            );
        }

        Complaint complaint = repository.findById(id)
                .orElseThrow(() ->
                        ApiException.notFound("Complaint")
                );

        complaint.setStatus(status);

        Complaint updated = repository.save(complaint);

        log.info(
                "Complaint {} status updated to {}",
                id,
                status
        );

        return toResponse(updated);
    }


    // =========================================
    // 5. ENTITY TO RESPONSE DTO MAPPING
    // =========================================

    private ComplaintResponse toResponse(Complaint complaint) {

        Student student = complaint.getStudent();

        StudentSummaryResponse studentSummary = null;

        if (student != null) {

            studentSummary = new StudentSummaryResponse(
                    student.getId(),
                    student.getName()
            );
        }

        return new ComplaintResponse(
                complaint.getId(),
                studentSummary,
                complaint.getTitle(),
                complaint.getDescription(),
                complaint.getStatus().name(),
                complaint.getCreatedAt()
        );
    }

}
