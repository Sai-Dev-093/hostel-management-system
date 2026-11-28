
package com.hostel.security;

import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {

    private PasswordPolicy() {
        // Utility class
    }

    public static void validate(String password) {

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password is required"
            );
        }

        // Minimum 8 characters
        int length = password.codePointCount(0, password.length());

        if (length < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters"
            );
        }

        // BCrypt supports a maximum of 72 UTF-8 bytes
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteLength > 72) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 UTF-8 bytes"
            );
        }

        // At least one uppercase letter
        boolean hasUppercase = password.codePoints()
                .anyMatch(Character::isUpperCase);

        if (!hasUppercase) {
            throw new IllegalArgumentException(
                    "Password must contain at least one uppercase letter"
            );
        }

        // At least one lowercase letter
        boolean hasLowercase = password.codePoints()
                .anyMatch(Character::isLowerCase);

        if (!hasLowercase) {
            throw new IllegalArgumentException(
                    "Password must contain at least one lowercase letter"
            );
        }

        // At least one digit
        boolean hasDigit = password.codePoints()
                .anyMatch(Character::isDigit);

        if (!hasDigit) {
            throw new IllegalArgumentException(
                    "Password must contain at least one number"
            );
        }

        // At least one special character (not whitespace)
        boolean hasSpecial = password.codePoints()
                .anyMatch(ch ->
                        !Character.isLetterOrDigit(ch)
                                && !Character.isWhitespace(ch)
                );

        if (!hasSpecial) {
            throw new IllegalArgumentException(
                    "Password must contain at least one special character"
            );
        }
    }
}
