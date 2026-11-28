
package com.hostel.security;

import com.hostel.exception.ApiException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class LoginRateLimitInterceptor
        implements HandlerInterceptor, WebMvcConfigurer {

    private final int maxAttempts;
    private final long windowMs;

    private final ConcurrentMap<String, AttemptWindow> clients =
            new ConcurrentHashMap<>();

    private final AtomicLong totalRequests = new AtomicLong();

    public LoginRateLimitInterceptor(
            @Value("${app.security.login-rate-limit.max-attempts:5}")
            int maxAttempts,

            @Value("${app.security.login-rate-limit.window-ms:900000}")
            long windowMs) {

        if (maxAttempts <= 0 || windowMs <= 0) {
            throw new IllegalArgumentException(
                    "Login rate-limit settings must be positive"
            );
        }

        this.maxAttempts = maxAttempts;
        this.windowMs = windowMs;
    }

    // Apply rate limiting only to the login endpoint
    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(this)
                .addPathPatterns("/api/auth/login");
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {

        // Only limit POST login requests
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }

        long now = System.currentTimeMillis();

        // Periodically remove expired IP entries
        if (totalRequests.incrementAndGet() % 100 == 0) {
            removeExpiredWindows(now);
        }

        String clientIp = request.getRemoteAddr();

        if (clientIp == null || clientIp.isBlank()) {
            clientIp = "unknown";
        }

        AtomicBoolean allowed = new AtomicBoolean(true);
        AtomicLong retryAfterSeconds = new AtomicLong(0);

        final String ip = clientIp;

        clients.compute(ip, (key, current) -> {

            // Create a new time window
            if (current == null ||
                    now - current.startedAt() >= windowMs) {

                return new AttemptWindow(now, 1);
            }

            // Maximum attempts already reached
            if (current.count() >= maxAttempts) {

                allowed.set(false);

                long remainingMs =
                        current.startedAt() + windowMs - now;

                retryAfterSeconds.set(
                        Math.max(1, (remainingMs + 999) / 1000)
                );

                return current;
            }

            // Record another login request
            return new AttemptWindow(
                    current.startedAt(),
                    current.count() + 1
            );
        });

        if (!allowed.get()) {

            response.setHeader(
                    "Retry-After",
                    String.valueOf(retryAfterSeconds.get())
            );

            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many login requests. Please try again later."
            );
        }

        return true;
    }

    // Remove expired entries to prevent unnecessary memory usage
    private void removeExpiredWindows(long now) {

        clients.entrySet().removeIf(entry ->
                now - entry.getValue().startedAt() >= windowMs
        );
    }

    private record AttemptWindow(
            long startedAt,
            int count
    ) {}
}
