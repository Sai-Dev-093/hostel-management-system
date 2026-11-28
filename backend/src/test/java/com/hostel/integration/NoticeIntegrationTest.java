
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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoticeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminCanPublishNoticeAndStudentCanReadButNotPublish()
            throws Exception {

        // 1. Register a new student
        String email = "notice." + UUID.randomUUID() + "@test.com";
        String password = "Hostel@123";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "name", "Notice Test Student",
                                        "email", email,
                                        "phone", "9876543210",
                                        "course", "CSE",
                                        "password", password
                                )
                        )))
                .andExpect(status().isCreated());

        // 2. Login as student
        String studentToken = loginAndGetToken(email, password);

        // 3. Login as admin
        String adminToken = loginAndGetToken(
                "admin",
                "IntegrationAdmin@123"
        );

        // 4. Prepare notice
        String noticeTitle =
                "Hostel Holiday Notice " + UUID.randomUUID();

        String noticeContent =
                "Hostel will remain closed during the scheduled holiday.";

        String noticeJson = objectMapper.writeValueAsString(
                Map.of(
                        "title", noticeTitle,
                        "content", noticeContent
                )
        );

        // 5. Admin publishes notice
        mockMvc.perform(post("/api/notices")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noticeJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(noticeTitle))
                .andExpect(jsonPath("$.content").value(noticeContent))
                .andExpect(jsonPath("$.postedBy").value("admin"))
                .andExpect(jsonPath("$.postedAt").isNotEmpty());

        // 6. Student can view published notices
        mockMvc.perform(get("/api/notices")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem(noticeTitle)));

        // 7. Student cannot publish notices
        mockMvc.perform(post("/api/notices")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noticeJson))
                .andExpect(status().isForbidden());

        // 8. Unauthenticated user cannot view notices
        mockMvc.perform(get("/api/notices"))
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
