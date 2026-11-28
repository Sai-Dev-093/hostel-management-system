
package com.hostel.security;

import com.hostel.entity.Role;
import com.hostel.entity.User;
import com.hostel.repository.UserRepository;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    @Mock
    private JwtUtil jwt;

    @Mock
    private UserRepository users;

    @InjectMocks
    private JwtFilter jwtFilter;


    // =========================================
    // SETUP AND CLEANUP
    // =========================================

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
    }


    // =========================================
    // HELPER METHOD
    // =========================================

    private MockFilterChain executeFilter(String authorization)
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setMethod("GET");
        request.setRequestURI("/api/dashboard");

        if (authorization != null) {
            request.addHeader(
                    "Authorization",
                    authorization
            );
        }

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        jwtFilter.doFilter(
                request,
                response,
                chain
        );

        return chain;
    }


    // =========================================
    // TEST 1: VALID JWT
    // =========================================

    @Test
    void validTokenAuthenticatesActiveUser() throws Exception {

        String token = "valid-token";
        String username = "student@example.com";

        User user = new User(
                1L,
                username,
                "hashedPassword",
                Role.STUDENT,
                true
        );

        when(jwt.username(token))
                .thenReturn(username);

        when(users.findByUsername(username))
                .thenReturn(Optional.of(user));

        MockFilterChain chain =
                executeFilter("Bearer " + token);

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        assertNotNull(authentication);

        assertTrue(authentication.isAuthenticated());

        assertEquals(
                username,
                authentication.getPrincipal()
        );

        assertTrue(
                authentication.getAuthorities()
                        .contains(
                                new SimpleGrantedAuthority("ROLE_STUDENT")
                        )
        );

        assertNotNull(chain.getRequest());

        verify(jwt).username(token);
        verify(users).findByUsername(username);
    }


    // =========================================
    // TEST 2: EXPIRED JWT
    // =========================================

    @Test
    void expiredTokenIsRejected() throws Exception {

        String token = "expired-token";

        // Simulate an authentication that must be cleared
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                "old-user",
                                null,
                                List.of(
                                        new SimpleGrantedAuthority("ROLE_ADMIN")
                                )
                        )
                );

        when(jwt.username(token))
                .thenThrow(
                        new ExpiredJwtException(
                                null,
                                null,
                                "JWT has expired"
                        )
                );

        MockFilterChain chain =
                executeFilter("Bearer " + token);

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        assertNotNull(chain.getRequest());

        verify(jwt).username(token);

        verifyNoInteractions(users);
    }


    // =========================================
    // TEST 3: MALFORMED JWT
    // =========================================

    @Test
    void malformedTokenIsRejected() throws Exception {

        String token = "malformed-token";

        when(jwt.username(token))
                .thenThrow(
                        new JwtException("Malformed JWT")
                );

        MockFilterChain chain =
                executeFilter("Bearer " + token);

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        assertNotNull(chain.getRequest());

        verify(jwt).username(token);

        verifyNoInteractions(users);
    }


    // =========================================
    // TEST 4: INACTIVE USER
    // =========================================

    @Test
    void inactiveUserIsRejected() throws Exception {

        String token = "inactive-user-token";
        String username = "inactive@example.com";

        User inactiveUser = new User(
                2L,
                username,
                "hashedPassword",
                Role.STUDENT,
                false
        );

        when(jwt.username(token))
                .thenReturn(username);

        when(users.findByUsername(username))
                .thenReturn(Optional.of(inactiveUser));

        MockFilterChain chain =
                executeFilter("Bearer " + token);

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        assertNotNull(chain.getRequest());

        verify(jwt).username(token);
        verify(users).findByUsername(username);
    }


    // =========================================
    // TEST 5: USER DOES NOT EXIST
    // =========================================

    @Test
    void unknownUserIsRejected() throws Exception {

        String token = "unknown-user-token";
        String username = "unknown@example.com";

        when(jwt.username(token))
                .thenReturn(username);

        when(users.findByUsername(username))
                .thenReturn(Optional.empty());

        MockFilterChain chain =
                executeFilter("Bearer " + token);

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        assertNotNull(chain.getRequest());

        verify(jwt).username(token);
        verify(users).findByUsername(username);
    }


    // =========================================
    // TEST 6: NO AUTHORIZATION HEADER
    // =========================================

    @Test
    void missingAuthorizationHeaderDoesNotAuthenticate()
            throws Exception {

        MockFilterChain chain = executeFilter(null);

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        assertNotNull(chain.getRequest());

        verifyNoInteractions(jwt, users);
    }

}
