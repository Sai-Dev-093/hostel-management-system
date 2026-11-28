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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoomAllocationIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Test
    void roomCanBeCreatedAllocatedAndVacated()
            throws Exception {

        // -------------------------------------
        // STEP 1: Generate unique student details
        // -------------------------------------

        String email =
                "room-" + UUID.randomUUID() + "@example.com";

        String password = "Hostel@123";

        String roomNumber =
                "IT-" + UUID.randomUUID().toString().substring(0, 8);


        // -------------------------------------
        // STEP 2: Register a student
        // -------------------------------------

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Room Test Student",
                                    "email": "%s",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "%s"
                                }
                                """.formatted(email, password))
                )
                .andExpect(status().isCreated());


        // -------------------------------------
        // STEP 3: Login as the student
        // -------------------------------------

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


        // -------------------------------------
        // STEP 4: Login as the default ADMIN
        // -------------------------------------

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


        // -------------------------------------
        // STEP 5: Get the registered student ID
        // -------------------------------------

        MvcResult profileResult = mvc.perform(
                        get("/api/me")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room").value(
                        org.hamcrest.Matchers.nullValue()
                ))
                .andReturn();

        JsonNode profileJson = objectMapper.readTree(
                profileResult.getResponse().getContentAsString()
        );

        long studentId = profileJson.get("id").asLong();


        // -------------------------------------
        // STEP 6: Create a new room as ADMIN
        // -------------------------------------

        MvcResult createRoomResult = mvc.perform(
                        post("/api/rooms")
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "roomNumber": "%s",
                                    "capacity": 2,
                                    "occupied": 0
                                }
                                """.formatted(roomNumber))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomNumber")
                        .value(roomNumber))
                .andExpect(jsonPath("$.capacity").value(2))
                .andExpect(jsonPath("$.occupied").value(0))
                .andReturn();

        JsonNode roomJson = objectMapper.readTree(
                createRoomResult.getResponse().getContentAsString()
        );

        long roomId = roomJson.get("id").asLong();


        // -------------------------------------
        // STEP 7: Allocate the room to the student
        // -------------------------------------

        mvc.perform(
                        post("/api/rooms/{roomId}/allocate/{studentId}",
                                roomId, studentId)
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(studentId))
                .andExpect(jsonPath("$.room.roomNumber")
                        .value(roomNumber))
                .andExpect(jsonPath("$.room.occupied").value(1));


        // -------------------------------------
        // STEP 8: Verify student profile
        // -------------------------------------

        mvc.perform(
                        get("/api/me")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room.roomNumber")
                        .value(roomNumber));


        // -------------------------------------
        // STEP 9: Verify database occupancy = 1
        // -------------------------------------

        assertRoomOccupancy(
                adminToken,
                roomId,
                1
        );


        // -------------------------------------
        // STEP 10: Vacate the student's room
        // -------------------------------------

        mvc.perform(
                        post("/api/rooms/vacate/{studentId}", studentId)
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(studentId))
                .andExpect(jsonPath("$.room").value(
                        org.hamcrest.Matchers.nullValue()
                ));


        // -------------------------------------
        // STEP 11: Verify student profile again
        // -------------------------------------

        mvc.perform(
                        get("/api/me")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room").value(
                        org.hamcrest.Matchers.nullValue()
                ));


        // -------------------------------------
        // STEP 12: Verify database occupancy = 0
        // -------------------------------------

        assertRoomOccupancy(
                adminToken,
                roomId,
                0
        );
    }


    // =========================================
    // HELPER: VERIFY ROOM OCCUPANCY FROM DATABASE
    // =========================================

    private void assertRoomOccupancy(
            String adminToken,
            long roomId,
            int expectedOccupied
    ) throws Exception {

        MvcResult result = mvc.perform(
                        get("/api/rooms")
                                .header(
                                        "Authorization",
                                        "Bearer " + adminToken
                                )
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode rooms = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        boolean roomFound = false;

        for (JsonNode room : rooms) {

            if (room.path("id").asLong() == roomId) {

                roomFound = true;

                assertEquals(
                        expectedOccupied,
                        room.path("occupied").asInt(),
                        "Room occupancy does not match expected value"
                );

                break;
            }
        }

        assertTrue(
                roomFound,
                "Created room must exist in the database"
        );
    }
}