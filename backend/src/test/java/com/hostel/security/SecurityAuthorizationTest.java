
package com.hostel.security;

import com.hostel.controller.AuthController;
import com.hostel.controller.DashboardController;
import com.hostel.controller.MeController;

import com.hostel.dto.Dtos.DashboardDto;
import com.hostel.dto.Dtos.StudentResponse;
import com.hostel.dto.Dtos.UserResponse;

import com.hostel.entity.Role;
import com.hostel.entity.User;

import com.hostel.repository.UserRepository;

import com.hostel.service.AttendanceService;
import com.hostel.service.AuthService;
import com.hostel.service.ComplaintService;
import com.hostel.service.DashboardService;
import com.hostel.service.PaymentService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = {
                DashboardController.class,
                AuthController.class,
                MeController.class
        },
        properties = {
                "app.cors.allowed-origins=http://localhost:5500"
        }
)
@Import(SecurityConfig.class)
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    // =========================================
    // MOCK SERVICES
    // =========================================

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private AuthService authService;

    @MockBean
    private StudentService studentService;

    @MockBean
    private ComplaintService complaintService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private AttendanceService attendanceService;

    // JWT filter dependencies
    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    // =========================================
    // TEST 1: ADMIN CAN ACCESS DASHBOARD
    // =========================================

    @Test
    void adminCanAccessDashboard() throws Exception {

        when(dashboardService.stats())
                .thenReturn(
                        new DashboardDto(10, 20, 5, 15, 2, 3)
                );

        mockMvc.perform(
                        get("/api/dashboard")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(10));

        verify(dashboardService).stats();
    }


    // =========================================
    // TEST 2: WARDEN CAN ACCESS DASHBOARD
    // =========================================

    @Test
    void wardenCanAccessDashboard() throws Exception {

        when(dashboardService.stats())
                .thenReturn(
                        new DashboardDto(10, 20, 5, 15, 2, 3)
                );

        mockMvc.perform(
                        get("/api/dashboard")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk());

        verify(dashboardService).stats();
    }


    // =========================================
    // TEST 3: STUDENT CANNOT ACCESS DASHBOARD
    // =========================================

    @Test
    void studentCannotAccessDashboard() throws Exception {

        mockMvc.perform(
                        get("/api/dashboard")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(dashboardService);
    }


    // =========================================
    // TEST 4: STUDENT CAN ACCESS OWN PROFILE
    // =========================================

    @Test
    void studentCanAccessOwnProfile() throws Exception {

        StudentResponse student = new StudentResponse(
                1L,
                "Test Student",
                "student@example.com",
                "9876543210",
                "CSE",
                true,
                null
        );

        // IMPORTANT:
        // Mock the response method used by MeController.
        when(studentService.byUsernameResponse("student"))
                .thenReturn(student);

        mockMvc.perform(
                        get("/api/me")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.email").value("student@example.com"));

        verify(studentService).byUsernameResponse("student");
    }


    // =========================================
    // TEST 5: ADMIN CANNOT ACCESS STUDENT PROFILE
    // =========================================

    @Test
    void adminCannotAccessStudentProfile() throws Exception {

        mockMvc.perform(
                        get("/api/me")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(studentService);
    }


    // =========================================
    // TEST 6: ADMIN CAN CREATE WARDEN
    // =========================================

    @Test
    void adminCanCreateWarden() throws Exception {

        User warden = new User(
                10L,
                "newwarden",
                "hashedPassword",
                Role.WARDEN,
                true
        );

        when(authService.createWarden(any()))
                .thenReturn(warden);

        mockMvc.perform(
                        post("/api/admin/wardens")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "newwarden",
                                            "password": "Hostel@123"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newwarden"))
                .andExpect(jsonPath("$.role").value("WARDEN"));

        verify(authService).createWarden(any());
    }


    // =========================================
    // TEST 7: WARDEN CANNOT CREATE ANOTHER WARDEN
    // =========================================

    @Test
    void wardenCannotCreateAnotherWarden() throws Exception {

        mockMvc.perform(
                        post("/api/admin/wardens")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "anotherwarden",
                                            "password": "Hostel@123"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(authService);
    }


    // =========================================
    // TEST 8: STUDENT CANNOT CREATE WARDEN
    // =========================================

    @Test
    void studentCannotCreateWarden() throws Exception {

        mockMvc.perform(
                        post("/api/admin/wardens")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "anotherwarden",
                                            "password": "Hostel@123"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(authService);
    }


    // =========================================
    // TEST 9: UNAUTHENTICATED USER CANNOT ACCESS DASHBOARD
    // =========================================

    @Test
    void unauthenticatedUserCannotAccessDashboard()
            throws Exception {

        mockMvc.perform(
                        get("/api/dashboard")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(dashboardService);
    }
}
