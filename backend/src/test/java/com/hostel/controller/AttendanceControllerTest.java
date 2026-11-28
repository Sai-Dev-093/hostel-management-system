package com.hostel.controller;

import com.hostel.dto.Dtos.AttendanceRequest;
import com.hostel.dto.Dtos.AttendanceResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;
import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;
import com.hostel.service.AttendanceService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = AttendanceController.class,
        properties = {
                "app.cors.allowed-origins=http://localhost:5500"
        }
)
@Import(SecurityConfig.class)
class AttendanceControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AttendanceService attendanceService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;

    private final LocalDate testDate =
            LocalDate.of(2026, 11, 29);

    private AttendanceResponse sampleResponse() {

        return new AttendanceResponse(
                10L,
                new StudentSummaryResponse(
                        1L,
                        "Test Student"
                ),
                testDate,
                true
        );
    }


    // 1. ADMIN can mark attendance.

    @Test
    void adminCanMarkAttendance() throws Exception {

        when(attendanceService.mark(any(AttendanceRequest.class)))
                .thenReturn(sampleResponse());

        mvc.perform(
                        post("/api/attendance")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": 1,
                                    "date": "2026-11-29",
                                    "present": true
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.student.name")
                        .value("Test Student"))
                .andExpect(jsonPath("$.present").value(true));

        verify(attendanceService, times(1))
                .mark(any(AttendanceRequest.class));
    }


    // 2. WARDEN can mark attendance.

    @Test
    void wardenCanMarkAttendance() throws Exception {

        when(attendanceService.mark(any(AttendanceRequest.class)))
                .thenReturn(sampleResponse());

        mvc.perform(
                        post("/api/attendance")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": 1,
                                    "date": "2026-11-29",
                                    "present": true
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }


    // 3. ADMIN can retrieve all attendance records.

    @Test
    void adminCanGetAllAttendance() throws Exception {

        when(attendanceService.byDate(null))
                .thenReturn(List.of(sampleResponse()));

        mvc.perform(
                        get("/api/attendance")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].student.name")
                        .value("Test Student"));

        verify(attendanceService).byDate(null);
    }


    // 4. WARDEN can filter attendance by date.

    @Test
    void wardenCanGetAttendanceByDate() throws Exception {

        when(attendanceService.byDate(testDate))
                .thenReturn(List.of(sampleResponse()));

        mvc.perform(
                        get("/api/attendance")
                                .param("date", "2026-11-29")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].date")
                        .value("2026-11-29"));

        verify(attendanceService).byDate(testDate);
    }


    // 5. Invalid student ID must return 400.

    @Test
    void invalidStudentIdReturnsBadRequest() throws Exception {

        mvc.perform(
                        post("/api/attendance")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": 0,
                                    "date": "2026-11-29",
                                    "present": true
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(attendanceService, never())
                .mark(any(AttendanceRequest.class));
    }


    // 6. STUDENT cannot mark attendance.

    @Test
    void studentCannotMarkAttendance() throws Exception {

        mvc.perform(
                        post("/api/attendance")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "studentId": 1,
                                    "date": "2026-11-29",
                                    "present": true
                                }
                                """)
                )
                .andExpect(status().isForbidden());

        verify(attendanceService, never())
                .mark(any(AttendanceRequest.class));
    }


    // 7. STUDENT cannot access the staff attendance list.

    @Test
    void studentCannotGetAttendanceList() throws Exception {

        mvc.perform(
                        get("/api/attendance")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isForbidden());

        verify(attendanceService, never()).byDate(any());
    }


    // 8. Unauthenticated users cannot access attendance.

    @Test
    void unauthenticatedUserCannotGetAttendance() throws Exception {

        mvc.perform(
                        get("/api/attendance")
                )
                .andExpect(status().isUnauthorized());

        verify(attendanceService, never()).byDate(any());
    }


    // 9. Invalid date format must return 400.

    @Test
    void invalidDateFormatReturnsBadRequest() throws Exception {

        mvc.perform(
                        get("/api/attendance")
                                .param("date", "invalid-date")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isBadRequest());

        verify(attendanceService, never()).byDate(any());
    }
}