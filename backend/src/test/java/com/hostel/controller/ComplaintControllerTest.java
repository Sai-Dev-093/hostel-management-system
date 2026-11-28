
package com.hostel.controller;

import com.hostel.dto.Dtos.ComplaintRequest;
import com.hostel.dto.Dtos.ComplaintResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;

import com.hostel.entity.Complaint;

import com.hostel.repository.UserRepository;

import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;

import com.hostel.service.ComplaintService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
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
        controllers = ComplaintController.class,
        properties = {
                "app.cors.allowed-origins=http://localhost:5500"
        }
)
@Import(SecurityConfig.class)
class ComplaintControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ComplaintService complaintService;

    // Dependencies required by JWT filter
    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    // =========================================
    // HELPER: SAMPLE COMPLAINT RESPONSE
    // =========================================

    private ComplaintResponse sampleComplaint() {

        return new ComplaintResponse(
                1L,
                new StudentSummaryResponse(
                        1L,
                        "Test Student"
                ),
                "Water problem",
                "No water supply in the hostel",
                "OPEN",
                LocalDateTime.of(2026, 11, 29, 10, 0)
        );
    }


    // =========================================
    // HELPER: VALID REQUEST JSON
    // =========================================

    private String validComplaintJson() {

        return """
                {
                    "title": "Water problem",
                    "description": "No water supply in the hostel"
                }
                """;
    }


    // =========================================
    // TEST 1: STUDENT SUBMITS COMPLAINT
    // =========================================

    @Test
    void studentCanSubmitComplaint() throws Exception {

        when(complaintService.submit(
                eq("student"),
                any(ComplaintRequest.class)
        )).thenReturn(sampleComplaint());

        mockMvc.perform(
                        post("/api/complaints")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validComplaintJson())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Water problem"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.student.name")
                        .value("Test Student"));

        verify(complaintService).submit(
                eq("student"),
                any(ComplaintRequest.class)
        );
    }


    // =========================================
    // TEST 2: ADMIN GETS ALL COMPLAINTS
    // =========================================

    @Test
    void adminCanGetAllComplaints() throws Exception {

        when(complaintService.list(null))
                .thenReturn(List.of(sampleComplaint()));

        mockMvc.perform(
                        get("/api/complaints")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Water problem"));

        verify(complaintService).list(null);
    }


    // =========================================
    // TEST 3: FILTER COMPLAINTS BY STATUS
    // =========================================

    @Test
    void filterComplaintsByStatus() throws Exception {

        when(complaintService.list(Complaint.Status.OPEN))
                .thenReturn(List.of(sampleComplaint()));

        mockMvc.perform(
                        get("/api/complaints")
                                .param("status", "OPEN")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("OPEN"));

        verify(complaintService).list(Complaint.Status.OPEN);
    }


    // =========================================
    // TEST 4: WARDEN UPDATES COMPLAINT STATUS
    // =========================================

    @Test
    void wardenCanUpdateComplaintStatus() throws Exception {

        ComplaintResponse resolvedComplaint =
                new ComplaintResponse(
                        1L,
                        new StudentSummaryResponse(
                                1L,
                                "Test Student"
                        ),
                        "Water problem",
                        "No water supply in the hostel",
                        "RESOLVED",
                        LocalDateTime.of(2026, 11, 29, 10, 0)
                );

        when(complaintService.updateStatus(
                1L,
                Complaint.Status.RESOLVED
        )).thenReturn(resolvedComplaint);

        mockMvc.perform(
                        patch("/api/complaints/1/status")
                                .param("status", "RESOLVED")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        verify(complaintService).updateStatus(
                1L,
                Complaint.Status.RESOLVED
        );
    }


    // =========================================
    // TEST 5: INVALID COMPLAINT REQUEST
    // =========================================

    @Test
    void invalidComplaintRequestReturns400() throws Exception {

        mockMvc.perform(
                        post("/api/complaints")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "title": "",
                                            "description": ""
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());

        verifyNoInteractions(complaintService);
    }


    // =========================================
    // TEST 6: ADMIN CANNOT SUBMIT STUDENT COMPLAINT
    // =========================================

    @Test
    void adminCannotSubmitStudentComplaint() throws Exception {

        mockMvc.perform(
                        post("/api/complaints")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validComplaintJson())
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(complaintService);
    }


    // =========================================
    // TEST 7: STUDENT CANNOT VIEW ALL COMPLAINTS
    // =========================================

    @Test
    void studentCannotViewAllComplaints() throws Exception {

        mockMvc.perform(
                        get("/api/complaints")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(complaintService);
    }


    // =========================================
    // TEST 8: UNAUTHENTICATED USER CANNOT SUBMIT
    // =========================================

    @Test
    void unauthenticatedUserCannotSubmitComplaint()
            throws Exception {

        mockMvc.perform(
                        post("/api/complaints")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validComplaintJson())
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(complaintService);
    }

}
