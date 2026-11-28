
package com.hostel.service;

import com.hostel.dto.Dtos.PaymentRequest;
import com.hostel.dto.Dtos.PaymentResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;

import com.hostel.entity.Payment;
import com.hostel.entity.Student;

import com.hostel.exception.ApiException;

import com.hostel.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository repository;
    private final StudentService students;


    // =========================================
    // 1. CREATE PAYMENT
    // =========================================

    @Transactional
    public PaymentResponse create(PaymentRequest request) {

        if (request == null || request.studentId() == null) {

            throw ApiException.bad("Student ID is required");
        }

        if (request.amount() == null
                || request.amount().signum() <= 0) {

            throw ApiException.bad(
                    "Payment amount must be greater than zero"
            );
        }

        if (!StringUtils.hasText(request.description())) {

            throw ApiException.bad(
                    "Payment description is required"
            );
        }

        if (request.dueDate() == null) {

            throw ApiException.bad("Payment due date is required");
        }

        // Find the student.
        Student student = students.get(request.studentId());

        if (!student.isActive()) {

            throw ApiException.bad(
                    "Cannot create payment for inactive student"
            );
        }

        // Create payment.
        Payment payment = new Payment();

        payment.setStudent(student);
        payment.setAmount(request.amount());
        payment.setDescription(request.description().trim());
        payment.setDueDate(request.dueDate());
        payment.setStatus(Payment.Status.PENDING);

        Payment saved = repository.save(payment);

        log.info(
                "Payment created for student {}",
                student.getId()
        );

        // Convert entity to DTO before transaction closes.
        return toResponse(saved);
    }


    // =========================================
    // 2. GET ALL PAYMENTS
    // =========================================

    @Transactional(readOnly = true)
    public List<PaymentResponse> list(Payment.Status status) {

        List<Payment> payments = status == null
                ? repository.findAll()
                : repository.findByStatus(status);

        return payments.stream()
                .map(this::toResponse)
                .toList();
    }


    // =========================================
    // 3. GET LOGGED-IN STUDENT PAYMENTS
    // =========================================

    @Transactional(readOnly = true)
    public List<PaymentResponse> mine(String username) {

        Student student = students.byUsername(username);

        List<Payment> payments =
                repository.findByStudentId(student.getId());

        return payments.stream()
                .map(this::toResponse)
                .toList();
    }


    // =========================================
    // 4. MARK PAYMENT AS PAID
    // =========================================

    @Transactional
    public PaymentResponse markPaid(Long id) {

        Payment payment = repository.findById(id)
                .orElseThrow(() ->
                        ApiException.notFound("Payment")
                );

        if (payment.getStatus() == Payment.Status.PAID) {

            throw ApiException.bad(
                    "Payment is already marked as paid"
            );
        }

        payment.setStatus(Payment.Status.PAID);
        payment.setPaidDate(LocalDate.now());

        Payment updated = repository.save(payment);

        log.info("Payment {} marked as paid", id);

        // Convert entity to DTO before transaction closes.
        return toResponse(updated);
    }


    // =========================================
    // 5. ENTITY TO RESPONSE DTO MAPPING
    // =========================================

    private PaymentResponse toResponse(Payment payment) {

        Student student = payment.getStudent();

        StudentSummaryResponse studentSummary = null;

        if (student != null) {

            studentSummary = new StudentSummaryResponse(
                    student.getId(),
                    student.getName()
            );
        }

        return new PaymentResponse(
                payment.getId(),
                studentSummary,
                payment.getAmount(),
                payment.getDescription(),
                payment.getDueDate(),
                payment.getStatus().name(),
                payment.getPaidDate()
        );
    }

}
