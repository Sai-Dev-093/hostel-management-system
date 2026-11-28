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
class StudentRegistrationIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Test
    void studentCanRegisterLoginAndAccessOwnProfile()
            throws Exception {

        // -------------------------------------
        // STEP 1: Prepare unique student details
        // -------------------------------------

        String email =
                "integration-" + UUID.randomUUID() + "@example.com";

        String password = "Hostel@123";


        // -------------------------------------
        // STEP 2: Register the student
        // -------------------------------------

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Integration Test Student",
                                    "email": "%s",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "%s"
                                }
                                """.formatted(email, password))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("Registration successful. Please login."));


        // -------------------------------------
        // STEP 3: Login with registered account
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
                .andExpect(jsonPath("$.username").value(email))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();


        // -------------------------------------
        // STEP 4: Extract the real JWT token
        // -------------------------------------

        String loginResponse =
                loginResult.getResponse().getContentAsString();

        JsonNode responseJson =
                objectMapper.readTree(loginResponse);

        String token =
                responseJson.get("token").asText();

        if (token == null || token.isBlank()) {
            throw new AssertionError(
                    "JWT token was not generated"
            );
        }


        // -------------------------------------
        // STEP 5: Access protected student profile
        // -------------------------------------

        mvc.perform(
                        get("/api/me")
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Integration Test Student"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.phone")
                        .value("9876543210"))
                .andExpect(jsonPath("$.course").value("CSE"))
                .andExpect(jsonPath("$.active").value(true));
    }
}