
package com.hostel.controller;

import com.hostel.dto.Dtos.PaymentRequest;
import com.hostel.dto.Dtos.PaymentResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;

import com.hostel.entity.Payment;

import com.hostel.repository.UserRepository;

import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;

import com.hostel.service.PaymentService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = PaymentController.class,
        properties = {
                "app.cors.allowed-origins=http://localhost:5500"
        }
)
@Import(SecurityConfig.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    // Dependencies required by JWT filter
    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    // =========================================
    // HELPER: SAMPLE PAYMENT RESPONSE
    // =========================================

    private PaymentResponse samplePayment() {

        return new PaymentResponse(
                1L,
                new StudentSummaryResponse(
                        1L,
                        "Test Student"
                ),
                new BigDecimal("5000.00"),
                "Hostel fee",
                LocalDate.of(2026, 12, 15),
                "PENDING",
                null
        );
    }


    // =========================================
    // HELPER: VALID PAYMENT REQUEST JSON
    // =========================================

    private String validPaymentJson() {

        return """
                {
                    "studentId": 1,
                    "amount": 5000.00,
                    "description": "Hostel fee",
                    "dueDate": "2026-12-15"
                }
                """;
    }


    // =========================================
    // TEST 1: CREATE PAYMENT
    // =========================================

    @Test
    void createPaymentReturns201() throws Exception {

        when(paymentService.create(any(PaymentRequest.class)))
                .thenReturn(samplePayment());

        mockMvc.perform(
                        post("/api/payments")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validPaymentJson())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.amount").value(5000.00))
                .andExpect(jsonPath("$.description").value("Hostel fee"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.student.name")
                        .value("Test Student"));

        verify(paymentService).create(any(PaymentRequest.class));
    }


    // =========================================
    // TEST 2: GET ALL PAYMENTS
    // =========================================

    @Test
    void getAllPaymentsReturns200() throws Exception {

        when(paymentService.list(null))
                .thenReturn(List.of(samplePayment()));

        mockMvc.perform(
                        get("/api/payments")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description")
                        .value("Hostel fee"))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"));

        verify(paymentService).list(null);
    }


    // =========================================
    // TEST 3: FILTER PAYMENTS BY STATUS
    // =========================================

    @Test
    void filterPaymentsByStatusReturns200() throws Exception {

        when(paymentService.list(Payment.Status.PENDING))
                .thenReturn(List.of(samplePayment()));

        mockMvc.perform(
                        get("/api/payments")
                                .param("status", "PENDING")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"));

        verify(paymentService).list(Payment.Status.PENDING);
    }


    // =========================================
    // TEST 4: MARK PAYMENT AS PAID
    // =========================================

    @Test
    void markPaymentAsPaidReturns200() throws Exception {

        PaymentResponse paidPayment =
                new PaymentResponse(
                        1L,
                        new StudentSummaryResponse(
                                1L,
                                "Test Student"
                        ),
                        new BigDecimal("5000.00"),
                        "Hostel fee",
                        LocalDate.of(2026, 12, 15),
                        "PAID",
                        LocalDate.of(2026, 11, 29)
                );

        when(paymentService.markPaid(1L))
                .thenReturn(paidPayment);

        mockMvc.perform(
                        patch("/api/payments/1/pay")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidDate")
                        .value("2026-11-29"));

        verify(paymentService).markPaid(1L);
    }


    // =========================================
    // TEST 5: INVALID PAYMENT REQUEST
    // =========================================

    @Test
    void invalidPaymentRequestReturns400() throws Exception {

        mockMvc.perform(
                        post("/api/payments")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "studentId": 0,
                                            "amount": 0,
                                            "description": "",
                                            "dueDate": null
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());

        verifyNoInteractions(paymentService);
    }


    // =========================================
    // TEST 6: WARDEN CAN CREATE PAYMENT
    // =========================================

    @Test
    void wardenCanCreatePayment() throws Exception {

        when(paymentService.create(any(PaymentRequest.class)))
                .thenReturn(samplePayment());

        mockMvc.perform(
                        post("/api/payments")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validPaymentJson())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(paymentService).create(any(PaymentRequest.class));
    }


    // =========================================
    // TEST 7: STUDENT CANNOT VIEW ALL PAYMENTS
    // =========================================

    @Test
    void studentCannotViewAllPayments() throws Exception {

        mockMvc.perform(
                        get("/api/payments")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(paymentService);
    }


    // =========================================
    // TEST 8: STUDENT CANNOT CREATE PAYMENT
    // =========================================

    @Test
    void studentCannotCreatePayment() throws Exception {

        mockMvc.perform(
                        post("/api/payments")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validPaymentJson())
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(paymentService);
    }


    // =========================================
    // TEST 9: UNAUTHENTICATED USER CANNOT ACCESS PAYMENTS
    // =========================================

    @Test
    void unauthenticatedUserCannotAccessPayments()
            throws Exception {

        mockMvc.perform(
                        get("/api/payments")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ));

        verifyNoInteractions(paymentService);
    }

}
