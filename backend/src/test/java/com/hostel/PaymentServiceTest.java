
package com.hostel;

import com.hostel.dto.Dtos.PaymentRequest;
import com.hostel.dto.Dtos.PaymentResponse;

import com.hostel.entity.Payment;
import com.hostel.entity.Student;

import com.hostel.exception.ApiException;

import com.hostel.repository.PaymentRepository;
import com.hostel.service.PaymentService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository repository;

    @Mock
    private StudentService students;

    @InjectMocks
    private PaymentService paymentService;


    // =========================================
    // HELPER: CREATE TEST STUDENT
    // =========================================

    private Student createStudent(Long id, boolean active) {

        Student student = new Student();

        student.setId(id);
        student.setName("Shreya");
        student.setEmail("test@example.com");
        student.setActive(active);

        return student;
    }


    // =========================================
    // HELPER: CREATE TEST PAYMENT
    // =========================================

    private Payment createPayment(
            Long id,
            Student student,
            Payment.Status status
    ) {

        Payment payment = new Payment();

        payment.setId(id);
        payment.setStudent(student);
        payment.setAmount(new BigDecimal("10000.00"));
        payment.setDescription("Hostel Fee");
        payment.setDueDate(LocalDate.of(2026, 12, 10));
        payment.setStatus(status);

        return payment;
    }


    // =========================================
    // 1. SUCCESSFUL PAYMENT CREATION
    // =========================================

    @Test
    void createPaymentSuccessfully() {

        Student student = createStudent(1L, true);

        PaymentRequest request = new PaymentRequest(
                1L,
                new BigDecimal("10000.00"),
                "  Hostel Fee  ",
                LocalDate.of(2026, 12, 10)
        );

        when(students.get(1L))
                .thenReturn(student);

        when(repository.save(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment payment = invocation.getArgument(0);
                    payment.setId(1L);
                    return payment;
                });

        PaymentResponse result = paymentService.create(request);

        assertNotNull(result);
        assertEquals(1L, result.id());

        assertNotNull(result.student());
        assertEquals(1L, result.student().id());
        assertEquals("Shreya", result.student().name());

        assertEquals(
                new BigDecimal("10000.00"),
                result.amount()
        );

        assertEquals("Hostel Fee", result.description());

        assertEquals(
                LocalDate.of(2026, 12, 10),
                result.dueDate()
        );

        assertEquals("PENDING", result.status());
        assertNull(result.paidDate());

        verify(students).get(1L);
        verify(repository).save(any(Payment.class));
    }


    // =========================================
    // 2. NULL REQUEST REJECTED
    // =========================================

    @Test
    void nullPaymentRequestRejected() {

        assertThrows(
                ApiException.class,
                () -> paymentService.create(null)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 3. NULL STUDENT ID REJECTED
    // =========================================

    @Test
    void nullStudentIdRejected() {

        PaymentRequest request = new PaymentRequest(
                null,
                new BigDecimal("10000.00"),
                "Hostel Fee",
                LocalDate.of(2026, 12, 10)
        );

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 4. NULL AMOUNT REJECTED
    // =========================================

    @Test
    void nullAmountRejected() {

        PaymentRequest request = new PaymentRequest(
                1L,
                null,
                "Hostel Fee",
                LocalDate.of(2026, 12, 10)
        );

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 5. ZERO AMOUNT REJECTED
    // =========================================

    @Test
    void zeroAmountRejected() {

        PaymentRequest request = new PaymentRequest(
                1L,
                BigDecimal.ZERO,
                "Hostel Fee",
                LocalDate.of(2026, 12, 10)
        );

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 6. NEGATIVE AMOUNT REJECTED
    // =========================================

    @Test
    void negativeAmountRejected() {

        PaymentRequest request = new PaymentRequest(
                1L,
                new BigDecimal("-500.00"),
                "Hostel Fee",
                LocalDate.of(2026, 12, 10)
        );

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 7. BLANK DESCRIPTION REJECTED
    // =========================================

    @Test
    void blankDescriptionRejected() {

        PaymentRequest request = new PaymentRequest(
                1L,
                new BigDecimal("10000.00"),
                "   ",
                LocalDate.of(2026, 12, 10)
        );

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 8. NULL DUE DATE REJECTED
    // =========================================

    @Test
    void nullDueDateRejected() {

        PaymentRequest request = new PaymentRequest(
                1L,
                new BigDecimal("10000.00"),
                "Hostel Fee",
                null
        );

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verifyNoInteractions(students, repository);
    }


    // =========================================
    // 9. INACTIVE STUDENT REJECTED
    // =========================================

    @Test
    void inactiveStudentPaymentRejected() {

        Student student = createStudent(1L, false);

        PaymentRequest request = new PaymentRequest(
                1L,
                new BigDecimal("10000.00"),
                "Hostel Fee",
                LocalDate.of(2026, 12, 10)
        );

        when(students.get(1L))
                .thenReturn(student);

        assertThrows(
                ApiException.class,
                () -> paymentService.create(request)
        );

        verify(repository, never()).save(any(Payment.class));
    }


    // =========================================
    // 10. GET ALL PAYMENTS
    // =========================================

    @Test
    void listAllPayments() {

        Student student = createStudent(1L, true);

        List<Payment> payments = List.of(
                createPayment(1L, student, Payment.Status.PENDING),
                createPayment(2L, student, Payment.Status.PAID)
        );

        when(repository.findAll())
                .thenReturn(payments);

        List<PaymentResponse> result =
                paymentService.list(null);

        assertEquals(2, result.size());

        assertEquals(1L, result.get(0).id());
        assertEquals(2L, result.get(1).id());

        assertEquals("PENDING", result.get(0).status());
        assertEquals("PAID", result.get(1).status());

        verify(repository).findAll();

        verify(repository, never())
                .findByStatus(any(Payment.Status.class));
    }


    // =========================================
    // 11. FILTER PAYMENTS BY STATUS
    // =========================================

    @Test
    void listPaymentsByStatus() {

        Student student = createStudent(1L, true);

        Payment payment = createPayment(
                1L,
                student,
                Payment.Status.PENDING
        );

        when(repository.findByStatus(Payment.Status.PENDING))
                .thenReturn(List.of(payment));

        List<PaymentResponse> result =
                paymentService.list(Payment.Status.PENDING);

        assertEquals(1, result.size());

        assertEquals("PENDING", result.get(0).status());
        assertEquals("Hostel Fee", result.get(0).description());

        verify(repository)
                .findByStatus(Payment.Status.PENDING);

        verify(repository, never()).findAll();
    }


    // =========================================
    // 12. GET MY PAYMENTS
    // =========================================

    @Test
    void getMyPaymentsSuccessfully() {

        Student student = createStudent(1L, true);

        List<Payment> payments = List.of(
                createPayment(1L, student, Payment.Status.PENDING),
                createPayment(2L, student, Payment.Status.PAID)
        );

        when(students.byUsername("test@example.com"))
                .thenReturn(student);

        when(repository.findByStudentId(1L))
                .thenReturn(payments);

        List<PaymentResponse> result =
                paymentService.mine("test@example.com");

        assertEquals(2, result.size());

        assertEquals(1L, result.get(0).student().id());
        assertEquals("Shreya", result.get(0).student().name());

        verify(students).byUsername("test@example.com");
        verify(repository).findByStudentId(1L);
    }


    // =========================================
    // 13. SUCCESSFUL PAYMENT MARKING
    // =========================================

    @Test
    void markPaymentAsPaidSuccessfully() {

        Student student = createStudent(1L, true);

        Payment payment = createPayment(
                1L,
                student,
                Payment.Status.PENDING
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(payment));

        when(repository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse result = paymentService.markPaid(1L);

        assertNotNull(result);

        assertEquals(1L, result.id());
        assertEquals("PAID", result.status());

        assertEquals(
                LocalDate.now(),
                result.paidDate()
        );

        verify(repository).findById(1L);
        verify(repository).save(payment);
    }


    // =========================================
    // 14. ALREADY PAID PAYMENT REJECTED
    // =========================================

    @Test
    void alreadyPaidPaymentRejected() {

        Student student = createStudent(1L, true);

        Payment payment = createPayment(
                1L,
                student,
                Payment.Status.PAID
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(payment));

        assertThrows(
                ApiException.class,
                () -> paymentService.markPaid(1L)
        );

        verify(repository).findById(1L);

        verify(repository, never())
                .save(any(Payment.class));
    }


    // =========================================
    // 15. PAYMENT NOT FOUND
    // =========================================

    @Test
    void missingPaymentRejected() {

        when(repository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ApiException.class,
                () -> paymentService.markPaid(100L)
        );

        verify(repository).findById(100L);

        verify(repository, never())
                .save(any(Payment.class));
    }

}
