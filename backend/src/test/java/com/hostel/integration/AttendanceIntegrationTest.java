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

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttendanceIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Test
    void attendanceCanBeMarkedRetrievedAndUpdated()
            throws Exception {

        // =====================================
        // STEP 1: Prepare student details
        // =====================================

        String email =
                "attendance-" + UUID.randomUUID() + "@example.com";

        String password = "Hostel@123";

        LocalDate attendanceDate = LocalDate.now().minusDays(1);


        // =====================================
        // STEP 2: Register a student
        // =====================================

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Attendance Test Student",
                                    "email": "%s",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "%s"
                                }
                                """.formatted(email, password))
                )
                .andExpect(status().isCreated());


        // =====================================
        // STEP 3: Login as student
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
        // STEP 5: Get student ID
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
        // STEP 6: ADMIN marks student PRESENT
        // =====================================

        MvcResult firstMarkResult = mvc.perform(
                        post("/api/attendance")
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": %d,
                                    "date": "%s",
                                    "present": true
                                }
                                """.formatted(studentId, attendanceDate))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student.id").value(studentId))
                .andExpect(jsonPath("$.student.name")
                        .value("Attendance Test Student"))
                .andExpect(jsonPath("$.date")
                        .value(attendanceDate.toString()))
                .andExpect(jsonPath("$.present").value(true))
                .andReturn();

        JsonNode firstAttendanceJson = objectMapper.readTree(
                firstMarkResult.getResponse().getContentAsString()
        );

        long attendanceId =
                firstAttendanceJson.get("id").asLong();


        // =====================================
        // STEP 7: Student retrieves own attendance
        // =====================================

        mvc.perform(
                        get("/api/me/attendance")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(attendanceId))
                .andExpect(jsonPath("$[0].date")
                        .value(attendanceDate.toString()))
                .andExpect(jsonPath("$[0].present").value(true));


        // =====================================
        // STEP 8: ADMIN updates same record to ABSENT
        // =====================================

        MvcResult updateResult = mvc.perform(
                        post("/api/attendance")
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": %d,
                                    "date": "%s",
                                    "present": false
                                }
                                """.formatted(studentId, attendanceDate))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.present").value(false))
                .andReturn();

        JsonNode updatedAttendanceJson = objectMapper.readTree(
                updateResult.getResponse().getContentAsString()
        );

        assertEquals(
                attendanceId,
                updatedAttendanceJson.get("id").asLong(),
                "Updating attendance should reuse the existing record"
        );


        // =====================================
        // STEP 9: Student verifies updated record
        // =====================================

        MvcResult studentAttendanceResult = mvc.perform(
                        get("/api/me/attendance")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(attendanceId))
                .andExpect(jsonPath("$[0].present").value(false))
                .andReturn();

        JsonNode finalAttendanceJson = objectMapper.readTree(
                studentAttendanceResult.getResponse().getContentAsString()
        );

        assertEquals(
                1,
                finalAttendanceJson.size(),
                "Only one attendance record should exist for this student and date"
        );
    }
}