package com.hostel.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Test
    void paymentCanBeCreatedRetrievedAndMarkedAsPaid()
            throws Exception {

        // =====================================
        // STEP 1: Prepare student details
        // =====================================

        String email =
                "payment-" + UUID.randomUUID() + "@example.com";

        String password = "Hostel@123";


        // =====================================
        // STEP 2: Register a student
        // =====================================

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Payment Test Student",
                                    "email": "%s",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "%s"
                                }
                                """.formatted(email, password))
                )
                .andExpect(status().isCreated());


        // =====================================
        // STEP 3: Login as the student
        // =====================================

        MvcResult studentLoginResult = mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "%s",
                                    "password": "%s"
                                }
                                """.formatted(email, password))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();

        JsonNode studentLoginJson = objectMapper.readTree(
                studentLoginResult.getResponse().getContentAsString()
        );

        String studentToken =
                studentLoginJson.get("token").asText();

        assertTrue(
                studentToken != null && !studentToken.isBlank(),
                "Student JWT must be generated"
        );


        // =====================================
        // STEP 4: Login as ADMIN
        // =====================================

        MvcResult adminLoginResult = mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "admin",
                                    "password": "IntegrationAdmin@123"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        JsonNode adminLoginJson = objectMapper.readTree(
                adminLoginResult.getResponse().getContentAsString()
        );

        String adminToken =
                adminLoginJson.get("token").asText();

        assertTrue(
                adminToken != null && !adminToken.isBlank(),
                "Admin JWT must be generated"
        );


        // =====================================
        // STEP 5: Get the student ID
        // =====================================

        MvcResult profileResult = mvc.perform(
                        get("/api/me")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode profileJson = objectMapper.readTree(
                profileResult.getResponse().getContentAsString()
        );

        long studentId = profileJson.get("id").asLong();


        // =====================================
        // STEP 6: ADMIN creates a payment
        // =====================================

        MvcResult createPaymentResult = mvc.perform(
                        post("/api/payments")
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": %d,
                                    "amount": 5000.00,
                                    "description": "Hostel Semester Fee",
                                    "dueDate": "2026-12-15"
                                }
                                """.formatted(studentId))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(5000.00))
                .andExpect(jsonPath("$.description")
                        .value("Hostel Semester Fee"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.student.id").value(studentId))
                .andReturn();

        JsonNode paymentJson = objectMapper.readTree(
                createPaymentResult.getResponse().getContentAsString()
        );

        long paymentId = paymentJson.get("id").asLong();


        // =====================================
        // STEP 7: Student retrieves own payments
        // =====================================

        mvc.perform(
                        get("/api/me/payments")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(paymentId))
                .andExpect(jsonPath("$[0].amount").value(5000.00))
                .andExpect(jsonPath("$[0].status").value("PENDING"));


        // =====================================
        // STEP 8: ADMIN marks payment as paid
        // =====================================

        mvc.perform(
                        patch("/api/payments/{id}/pay", paymentId)
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidDate").isNotEmpty());


        // =====================================
        // STEP 9: Student verifies updated payment
        // =====================================

        mvc.perform(
                        get("/api/me/payments")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(paymentId))
                .andExpect(jsonPath("$[0].status").value("PAID"))
                .andExpect(jsonPath("$[0].paidDate").isNotEmpty());
    }
}