
package com.hostel.security;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    // =========================================
    // SECURITY FILTER CHAIN
    // =========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper
    ) throws Exception {

        http
                .cors(Customizer.withDefaults())

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // =========================================
                // CUSTOM JSON SECURITY ERROR RESPONSES
                // =========================================

                .exceptionHandling(exception -> exception

                        // 401 - Unauthorized
                        .authenticationEntryPoint(
                                (request, response, ex) -> {

                                    response.setStatus(
                                            HttpStatus.UNAUTHORIZED.value()
                                    );

                                    response.setContentType(
                                            MediaType.APPLICATION_JSON_VALUE
                                    );

                                    response.setCharacterEncoding(
                                            StandardCharsets.UTF_8.name()
                                    );

                                    Map<String, Object> error = Map.of(
                                            "timestamp",
                                            LocalDateTime.now().toString(),
                                            "status",
                                            HttpStatus.UNAUTHORIZED.value(),
                                            "message",
                                            "Authentication required"
                                    );

                                    objectMapper.writeValue(
                                            response.getOutputStream(),
                                            error
                                    );
                                }
                        )

                        // 403 - Forbidden
                        .accessDeniedHandler(
                                (request, response, ex) -> {

                                    response.setStatus(
                                            HttpStatus.FORBIDDEN.value()
                                    );

                                    response.setContentType(
                                            MediaType.APPLICATION_JSON_VALUE
                                    );

                                    response.setCharacterEncoding(
                                            StandardCharsets.UTF_8.name()
                                    );

                                    Map<String, Object> error = Map.of(
                                            "timestamp",
                                            LocalDateTime.now().toString(),
                                            "status",
                                            HttpStatus.FORBIDDEN.value(),
                                            "message",
                                            "You do not have permission to access this resource"
                                    );

                                    objectMapper.writeValue(
                                            response.getOutputStream(),
                                            error
                                    );
                                }
                        )
                )

                // =========================================
                // ROLE-BASED AUTHORIZATION
                // =========================================

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/css/**",
                                "/js/**",
                                "/error",
                                "/api/auth/login",
                                "/api/auth/register",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // CORS preflight requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()

                        // ADMIN only
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        // STUDENT only
                        .requestMatchers("/api/me/**")
                        .hasRole("STUDENT")

                        // Students can submit complaints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/complaints"
                        ).hasRole("STUDENT")

                        // All authenticated users can view notices
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/notices"
                        ).authenticated()

                        // Remaining API endpoints
                        .requestMatchers("/api/**")
                        .hasAnyRole("ADMIN", "WARDEN")

                        // Deny all unmatched routes
                        .anyRequest()
                        .denyAll()
                )

                // JWT FILTER
                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // =========================================
    // CONFIGURABLE CORS
    // =========================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        // Read allowed origins from active profile
        List<String> origins = Arrays.stream(
                        allowedOrigins.split(",")
                )
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        if (origins.isEmpty()) {
            throw new IllegalStateException(
                    "At least one CORS allowed origin must be configured"
            );
        }

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(origins);

        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type"
        ));

        // Expose rate-limit retry information to frontend
        configuration.setExposedHeaders(List.of(
                "Retry-After"
        ));

        // JWT is sent through Authorization header, not cookies
        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }

    // =========================================
    // PASSWORD ENCODER
    // =========================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }
}
