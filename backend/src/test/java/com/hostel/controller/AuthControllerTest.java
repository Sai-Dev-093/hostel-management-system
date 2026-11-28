package com.hostel.controller;

import com.hostel.dto.Dtos.AuthResponse;
import com.hostel.dto.Dtos.LoginRequest;
import com.hostel.entity.Role;
import com.hostel.entity.User;
import com.hostel.exception.ApiException;
import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.security.SecurityConfig;
import com.hostel.service.AuthService;
import com.hostel.service.StudentService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private StudentService studentService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;


    // 1. Successful login.

    @Test
    void loginReturnsAuthenticationResponse() throws Exception {

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(
                        new AuthResponse(
                                "sample-jwt-token",
                                "STUDENT",
                                "student@example.com"
                        )
                );

        mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "student@example.com",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token")
                        .value("sample-jwt-token"))
                .andExpect(jsonPath("$.role")
                        .value("STUDENT"))
                .andExpect(jsonPath("$.username")
                        .value("student@example.com"));

        verify(authService)
                .login(any(LoginRequest.class));
    }


    // 2. Missing username returns 400.

    @Test
    void loginWithBlankUsernameReturnsBadRequest()
            throws Exception {

        mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(authService, never())
                .login(any(LoginRequest.class));
    }


    // 3. Missing password returns 400.

    @Test
    void loginWithBlankPasswordReturnsBadRequest()
            throws Exception {

        mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "student@example.com",
                                    "password": ""
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(authService, never())
                .login(any(LoginRequest.class));
    }


    // 4. Invalid credentials return 401.

    @Test
    void invalidLoginCredentialsReturnUnauthorized()
            throws Exception {

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(
                        new ApiException(
                                HttpStatus.UNAUTHORIZED,
                                "Invalid username or password"
                        )
                );

        mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "wrong@example.com",
                                    "password": "Wrong@123"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid username or password"));
    }


    // 5. Successful student registration.

    @Test
    void studentCanRegisterSuccessfully() throws Exception {

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Test Student",
                                    "email": "student@example.com",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("Registration successful. Please login."));

        verify(studentService)
                .create(any(
                        com.hostel.dto.Dtos.StudentRequest.class
                ));
    }


    // 6. Invalid email returns 400.

    @Test
    void registrationWithInvalidEmailReturnsBadRequest()
            throws Exception {

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Test Student",
                                    "email": "invalid-email",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(studentService, never())
                .create(any(
                        com.hostel.dto.Dtos.StudentRequest.class
                ));
    }


    // 7. Blank student name returns 400.

    @Test
    void registrationWithBlankNameReturnsBadRequest()
            throws Exception {

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "",
                                    "email": "student@example.com",
                                    "phone": "9876543210",
                                    "course": "CSE",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(studentService, never())
                .create(any(
                        com.hostel.dto.Dtos.StudentRequest.class
                ));
    }


    // 8. Blank phone number returns 400.

    @Test
    void registrationWithBlankPhoneReturnsBadRequest()
            throws Exception {

        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "name": "Test Student",
                                    "email": "student@example.com",
                                    "phone": "",
                                    "course": "CSE",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verify(studentService, never())
                .create(any(
                        com.hostel.dto.Dtos.StudentRequest.class
                ));
    }


    // 9. ADMIN can create a WARDEN.

    @Test
    void adminCanCreateWarden() throws Exception {

        User warden = new User(
                2L,
                "warden",
                "encoded-password",
                Role.WARDEN,
                true
        );

        when(authService.createWarden(any(LoginRequest.class)))
                .thenReturn(warden);

        mvc.perform(
                        post("/api/admin/wardens")
                                .with(user("admin").roles("ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "warden",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.username").value("warden"))
                .andExpect(jsonPath("$.role").value("WARDEN"))
                .andExpect(jsonPath("$.active").value(true));

        verify(authService)
                .createWarden(any(LoginRequest.class));
    }


    // 10. WARDEN cannot create another WARDEN.

    @Test
    void wardenCannotCreateAnotherWarden() throws Exception {

        mvc.perform(
                        post("/api/admin/wardens")
                                .with(user("warden").roles("WARDEN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "newwarden",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isForbidden());

        verify(authService, never())
                .createWarden(any(LoginRequest.class));
    }


    // 11. STUDENT cannot create a WARDEN.

    @Test
    void studentCannotCreateWarden() throws Exception {

        mvc.perform(
                        post("/api/admin/wardens")
                                .with(user("student").roles("STUDENT"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "newwarden",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isForbidden());

        verify(authService, never())
                .createWarden(any(LoginRequest.class));
    }


    // 12. Unauthenticated users cannot create a WARDEN.

    @Test
    void unauthenticatedUserCannotCreateWarden()
            throws Exception {

        mvc.perform(
                        post("/api/admin/wardens")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username": "newwarden",
                                    "password": "Hostel@123"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized());

        verify(authService, never())
                .createWarden(any(LoginRequest.class));
    }
}