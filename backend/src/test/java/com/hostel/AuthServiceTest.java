
package com.hostel;

import com.hostel.dto.Dtos.AuthResponse;
import com.hostel.dto.Dtos.LoginRequest;

import com.hostel.entity.Role;
import com.hostel.entity.User;

import com.hostel.exception.ApiException;

import com.hostel.repository.UserRepository;
import com.hostel.security.JwtUtil;
import com.hostel.service.AuthService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtUtil jwt;

    @InjectMocks
    private AuthService authService;


    // =========================================
    // 1. SUCCESSFUL LOGIN
    // =========================================

    @Test
    void loginSuccessful() {

        LoginRequest request =
                new LoginRequest("admin", "Admin@123");

        User user = new User(
                1L,
                "admin",
                "encoded-password",
                Role.ADMIN,
                true
        );

        when(users.findByUsername("admin"))
                .thenReturn(Optional.of(user));

        when(encoder.matches("Admin@123", "encoded-password"))
                .thenReturn(true);

        when(jwt.generate("admin", "ADMIN"))
                .thenReturn("jwt-token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("jwt-token", response.token());
        assertEquals("ADMIN", response.role());
        assertEquals("admin", response.username());

        verify(users).findByUsername("admin");
        verify(encoder).matches("Admin@123", "encoded-password");
        verify(jwt).generate("admin", "ADMIN");
    }


    // =========================================
    // 2. UNKNOWN USERNAME
    // =========================================

    @Test
    void loginFailsForUnknownUsername() {

        LoginRequest request =
                new LoginRequest("unknown", "Password@123");

        when(users.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                ApiException.class,
                () -> authService.login(request)
        );

        verify(users).findByUsername("unknown");
        verifyNoInteractions(jwt);
    }


    // =========================================
    // 3. INACTIVE USER
    // =========================================

    @Test
    void loginFailsForInactiveUser() {

        LoginRequest request =
                new LoginRequest("admin", "Admin@123");

        User user = new User(
                1L,
                "admin",
                "encoded-password",
                Role.ADMIN,
                false
        );

        when(users.findByUsername("admin"))
                .thenReturn(Optional.of(user));

        assertThrows(
                ApiException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(encoder, jwt);
    }


    // =========================================
    // 4. WRONG PASSWORD
    // =========================================

    @Test
    void loginFailsForWrongPassword() {

        LoginRequest request =
                new LoginRequest("admin", "WrongPassword");

        User user = new User(
                1L,
                "admin",
                "encoded-password",
                Role.ADMIN,
                true
        );

        when(users.findByUsername("admin"))
                .thenReturn(Optional.of(user));

        when(encoder.matches("WrongPassword", "encoded-password"))
                .thenReturn(false);

        assertThrows(
                ApiException.class,
                () -> authService.login(request)
        );

        verify(jwt, never()).generate(any(), any());
    }


    // =========================================
    // 5. NULL LOGIN REQUEST
    // =========================================

    @Test
    void nullLoginRequestRejected() {

        assertThrows(
                ApiException.class,
                () -> authService.login(null)
        );

        verifyNoInteractions(users, encoder, jwt);
    }


    // =========================================
    // 6. SUCCESSFUL WARDEN CREATION
    // =========================================

    @Test
    void createWardenSuccessfully() {

        LoginRequest request =
                new LoginRequest("warden1", "Warden@123");

        when(users.existsByUsername("warden1"))
                .thenReturn(false);

        when(encoder.encode("Warden@123"))
                .thenReturn("hashed-password");

        when(users.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User created = authService.createWarden(request);

        assertNotNull(created);
        assertEquals("warden1", created.getUsername());
        assertEquals("hashed-password", created.getPassword());
        assertEquals(Role.WARDEN, created.getRole());
        assertTrue(created.isActive());

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(users).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("warden1", savedUser.getUsername());
        assertEquals(Role.WARDEN, savedUser.getRole());

        verify(encoder).encode("Warden@123");
    }


    // =========================================
    // 7. DUPLICATE WARDEN USERNAME
    // =========================================

    @Test
    void duplicateWardenUsernameRejected() {

        LoginRequest request =
                new LoginRequest("warden1", "Warden@123");

        when(users.existsByUsername("warden1"))
                .thenReturn(true);

        assertThrows(
                ApiException.class,
                () -> authService.createWarden(request)
        );

        verify(users).existsByUsername("warden1");
        verify(users, never()).save(any(User.class));
        verifyNoInteractions(encoder);
    }


    // =========================================
    // 8. SHORT WARDEN PASSWORD
    // =========================================

    @Test
    void shortWardenPasswordRejected() {

        LoginRequest request =
                new LoginRequest("warden1", "123");

        assertThrows(
                ApiException.class,
                () -> authService.createWarden(request)
        );

        verifyNoInteractions(users, encoder, jwt);
    }


    // =========================================
    // 9. NULL WARDEN REQUEST
    // =========================================

    @Test
    void nullWardenRequestRejected() {

        assertThrows(
                ApiException.class,
                () -> authService.createWarden(null)
        );

        verifyNoInteractions(users, encoder, jwt);
    }

}
