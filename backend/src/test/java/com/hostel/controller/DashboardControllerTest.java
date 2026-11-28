package com.hostel.controller;

import com.hostel.dto.Dtos.DashboardDto;
import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;
import com.hostel.service.DashboardService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = DashboardController.class)
@Import(SecurityConfig.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    private DashboardDto sampleDashboard() {

        return new DashboardDto(
                120L,
                30L,
                40L,
                20L,
                5L,
                8L
        );
    }


    // 1. ADMIN can access the dashboard.

    @Test
    void adminCanGetDashboard() throws Exception {

        when(dashboardService.stats())
                .thenReturn(sampleDashboard());

        mvc.perform(
                        get("/api/dashboard")
                                .with(user("admin").roles("ADMIN"))
                )
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalStudents").value(120))
                .andExpect(jsonPath("$.totalRooms").value(30))
                .andExpect(jsonPath("$.occupiedBeds").value(40))
                .andExpect(jsonPath("$.availableBeds").value(20))
                .andExpect(jsonPath("$.openComplaints").value(5))
                .andExpect(jsonPath("$.pendingPayments").value(8));

        verify(dashboardService, times(1)).stats();
    }


    // 2. WARDEN can access the dashboard.

    @Test
    void wardenCanGetDashboard() throws Exception {

        when(dashboardService.stats())
                .thenReturn(sampleDashboard());

        mvc.perform(
                        get("/api/dashboard")
                                .with(user("warden").roles("WARDEN"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(120))
                .andExpect(jsonPath("$.availableBeds").value(20));

        verify(dashboardService).stats();
    }


    // 3. STUDENT cannot access the staff dashboard.

    @Test
    void studentCannotGetDashboard() throws Exception {

        mvc.perform(
                        get("/api/dashboard")
                                .with(user("student").roles("STUDENT"))
                )
                .andExpect(status().isForbidden());

        verify(dashboardService, never()).stats();
    }


    // 4. Unauthenticated users cannot access the dashboard.

    @Test
    void unauthenticatedUserCannotGetDashboard()
            throws Exception {

        mvc.perform(
                        get("/api/dashboard")
                )
                .andExpect(status().isUnauthorized());

        verify(dashboardService, never()).stats();
    }
}