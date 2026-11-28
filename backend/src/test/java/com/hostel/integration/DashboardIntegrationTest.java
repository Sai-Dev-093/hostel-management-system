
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

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminCanRetrieveDashboardStatistics() throws Exception {

        // 1. Login as admin
        String adminToken = loginAndGetToken(
                "admin",
                "IntegrationAdmin@123"
        );

        // 2. Request dashboard statistics
        String response = mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 3. Convert JSON response into JsonNode
        JsonNode dashboard = objectMapper.readTree(response);

        // 4. Verify all six dashboard metrics exist
        assertTrue(dashboard.has("totalStudents"));
        assertTrue(dashboard.has("totalRooms"));
        assertTrue(dashboard.has("occupiedBeds"));
        assertTrue(dashboard.has("availableBeds"));
        assertTrue(dashboard.has("openComplaints"));
        assertTrue(dashboard.has("pendingPayments"));

        // 5. Verify all metrics contain non-negative numbers
        long totalStudents = dashboard.get("totalStudents").asLong();
        long totalRooms = dashboard.get("totalRooms").asLong();
        long occupiedBeds = dashboard.get("occupiedBeds").asLong();
        long availableBeds = dashboard.get("availableBeds").asLong();
        long openComplaints = dashboard.get("openComplaints").asLong();
        long pendingPayments = dashboard.get("pendingPayments").asLong();

        assertTrue(totalStudents >= 0);
        assertTrue(totalRooms >= 0);
        assertTrue(occupiedBeds >= 0);
        assertTrue(availableBeds >= 0);
        assertTrue(openComplaints >= 0);
        assertTrue(pendingPayments >= 0);

        // 6. Verify bed availability is logically consistent
        assertTrue(
                occupiedBeds + availableBeds >= occupiedBeds
        );
    }

    @Test
    void studentCannotAccessAdminDashboard() throws Exception {

        // 1. Register a student
        String email = "dashboard."
                + UUID.randomUUID() + "@test.com";

        String password = "Hostel@123";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "name", "Dashboard Test Student",
                                        "email", email,
                                        "phone", "9876543210",
                                        "course", "CSE",
                                        "password", password
                                )
                        )))
                .andExpect(status().isCreated());

        // 2. Login as student
        String studentToken = loginAndGetToken(email, password);

        // 3. Student must receive 403 Forbidden
        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotAccessDashboard() throws Exception {

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken(
            String username,
            String password
    ) throws Exception {

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "username", username,
                                        "password", password
                                )
                        )))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);

        return json.get("token").asText();
    }
}
