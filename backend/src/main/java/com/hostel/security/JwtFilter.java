
package com.hostel.security;

import com.hostel.entity.User;
import com.hostel.repository.UserRepository;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwt;
    private final UserRepository users;

    @Override
    protected void doFilterInternal(
            HttpServletRequest req,
            HttpServletResponse res,
            FilterChain chain
    ) throws ServletException, IOException {

        String header = req.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7).trim();

            try {

                // Reject an empty token
                if (token.isBlank()) {
                    throw new IllegalArgumentException("Empty JWT token");
                }

                // Validate token and extract username
                String username = jwt.username(token);

                // Reject tokens without a valid subject
                if (username == null || username.isBlank()) {
                    throw new JwtException("JWT subject is missing");
                }

                // Fetch the current user from the database
                users.findByUsername(username)
                        .filter(User::isActive)
                        .ifPresentOrElse(user -> {

                            // Always use the current database role
                            SimpleGrantedAuthority authority =
                                    new SimpleGrantedAuthority(
                                            "ROLE_" + user.getRole()
                                    );

                            // Create authenticated user
                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            user.getUsername(),
                                            null,
                                            List.of(authority)
                                    );

                            // Store authentication
                            SecurityContextHolder.getContext()
                                    .setAuthentication(authentication);

                        }, SecurityContextHolder::clearContext);

            } catch (JwtException | IllegalArgumentException ex) {

                // Invalid, malformed or expired token
                SecurityContextHolder.clearContext();

                // Never log the actual JWT token
                log.debug("JWT authentication failed: invalid or expired token");
            }
        }

        // Continue the request.
        // Protected endpoints will receive 401 if authentication is absent.
        chain.doFilter(req, res);
    }
}
