package com.hostel.controller;

import com.hostel.dto.Dtos.StudentResponse;
import com.hostel.dto.Dtos.ComplaintResponse;
import com.hostel.dto.Dtos.PaymentResponse;
import com.hostel.dto.Dtos.AttendanceResponse;
import com.hostel.dto.Dtos.StudentSummaryResponse;

import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;

import com.hostel.service.StudentService;
import com.hostel.service.ComplaintService;
import com.hostel.service.PaymentService;
import com.hostel.service.AttendanceService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(controllers = MeController.class)
@Import(SecurityConfig.class)
class MeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private StudentService studentService;

    @MockBean
    private ComplaintService complaintService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private AttendanceService attendanceService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    private StudentResponse sampleStudent() {

        return new StudentResponse(
                1L,
                "Test Student",
                "student@example.com",
                "9876543210",
                "CSE",
                true,
                null
        );
    }


    private ComplaintResponse sampleComplaint() {

        return new ComplaintResponse(
                10L,
                new StudentSummaryResponse(
                        1L,
                        "Test Student"
                ),
                "Water problem",
                "No water in the hostel bathroom.",
                "OPEN",
                LocalDateTime.of(2026, 11, 29, 10, 0)
        );
    }


    private PaymentResponse samplePayment() {

        return new PaymentResponse(
                20L,
                new StudentSummaryResponse(
                        1L,
                        "Test Student"
                ),
                new BigDecimal("5000.00"),
                "Hostel Fee",
                LocalDate.of(2026, 12, 15),
                "PENDING",
                null
        );
    }


    private AttendanceResponse sampleAttendance() {

        return new AttendanceResponse(
                30L,
                new StudentSummaryResponse(
                        1L,
                        "Test Student"
                ),
                LocalDate.of(2026, 11, 29),
                true
        );
    }


    // 1. Student can get own profile.

    @Test
    void studentCanGetOwnProfile() throws Exception {

        when(studentService.byUsernameResponse("student"))
                .thenReturn(sampleStudent());

        mvc.perform(
                        get("/api/me")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Test Student"))
                .andExpect(jsonPath("$.email")
                        .value("student@example.com"))
                .andExpect(jsonPath("$.phone")
                        .value("9876543210"))
                .andExpect(jsonPath("$.course")
                        .value("CSE"))
                .andExpect(jsonPath("$.active").value(true));

        verify(studentService)
                .byUsernameResponse("student");
    }


    // 2. Student can get own complaints.

    @Test
    void studentCanGetOwnComplaints() throws Exception {

        when(complaintService.mine("student"))
                .thenReturn(List.of(sampleComplaint()));

        mvc.perform(
                        get("/api/me/complaints")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].title")
                        .value("Water problem"))
                .andExpect(jsonPath("$[0].status")
                        .value("OPEN"))
                .andExpect(jsonPath("$[0].student.name")
                        .value("Test Student"));

        verify(complaintService).mine("student");
    }


    // 3. Student can get own payments.

    @Test
    void studentCanGetOwnPayments() throws Exception {

        when(paymentService.mine("student"))
                .thenReturn(List.of(samplePayment()));

        mvc.perform(
                        get("/api/me/payments")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20))
                .andExpect(jsonPath("$[0].amount")
                        .value(5000.00))
                .andExpect(jsonPath("$[0].description")
                        .value("Hostel Fee"))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"));

        verify(paymentService).mine("student");
    }


    // 4. Student can get own attendance.

    @Test
    void studentCanGetOwnAttendance() throws Exception {

        when(attendanceService.mine("student"))
                .thenReturn(List.of(sampleAttendance()));

        mvc.perform(
                        get("/api/me/attendance")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(30))
                .andExpect(jsonPath("$[0].date")
                        .value("2026-11-29"))
                .andExpect(jsonPath("$[0].present")
                        .value(true));

        verify(attendanceService).mine("student");
    }


    // 5. Admin cannot access student profile.

    @Test
    void adminCannotAccessStudentProfile() throws Exception {

        mvc.perform(
                        get("/api/me")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                studentService,
                complaintService,
                paymentService,
                attendanceService
        );
    }


    // 6. Warden cannot access student profile.

    @Test
    void wardenCannotAccessStudentProfile() throws Exception {

        mvc.perform(
                        get("/api/me")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(
                studentService,
                complaintService,
                paymentService,
                attendanceService
        );
    }


    // 7. Admin cannot access student payments.

    @Test
    void adminCannotAccessStudentPayments() throws Exception {

        mvc.perform(
                        get("/api/me/payments")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(paymentService);
    }


    // 8. Unauthenticated user cannot access profile.

    @Test
    void unauthenticatedUserCannotAccessProfile()
            throws Exception {

        mvc.perform(
                        get("/api/me")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(
                studentService,
                complaintService,
                paymentService,
                attendanceService
        );
    }
}