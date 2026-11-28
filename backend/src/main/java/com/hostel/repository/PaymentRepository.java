package com.hostel.repository;

import com.hostel.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByStatus(Payment.Status status);

    List<Payment> findByStudentId(Long studentId);

    long countByStatus(Payment.Status status);
}