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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentComplaintIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Test
    void studentCanSubmitComplaintAndRetrieveIt()
            throws Exception {

        // -------------------------------------
        // STEP 1: Create a unique student account
        // -------------------------------------

        String email =
                "complaint-" + UUID.randomUUID() + "@example.com";

        String password = "Hostel@123";

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Complaint Test Student",
                                    "email": "%s",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "%s"
                                }
                                """.formatted(email, password))
                )
                .andExpect(status().isCreated());


        // -------------------------------------
        // STEP 2: Login and get JWT
        // -------------------------------------

        MvcResult loginResult = mvc.perform(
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


        JsonNode loginJson = objectMapper.readTree(
                loginResult.getResponse().getContentAsString()
        );

        String token = loginJson.get("token").asText();

        if (token == null || token.isBlank()) {
            throw new AssertionError("JWT token was not generated");
        }


        // -------------------------------------
        // STEP 3: Submit a complaint
        // -------------------------------------

        mvc.perform(
                        post("/api/complaints")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "title": "Water Supply Problem",
                                    "description": "Water is not available in the hostel bathroom."
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Water Supply Problem"))
                .andExpect(jsonPath("$.description")
                        .value("Water is not available in the hostel bathroom."))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.student.name")
                        .value("Complaint Test Student"));


        // -------------------------------------
        // STEP 4: Retrieve student's complaints
        // -------------------------------------

        mvc.perform(
                        get("/api/me/complaints")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Water Supply Problem"))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].student.name")
                        .value("Complaint Test Student"));
    }
}