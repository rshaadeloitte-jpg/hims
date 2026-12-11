package com.hims.iam.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** Auth request/response contracts for /api/v1/auth/*. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds,
                                long userId, String username, List<String> roles,
                                String fullName, Long unitId, String hospitalName, String hospitalCode, Boolean onboardingCompleted) {

        public LoginResponse(String accessToken, String tokenType, long expiresInSeconds,
                             long userId, String username, List<String> roles) {
            this(accessToken, tokenType, expiresInSeconds, userId, username, roles, null, null, null, null, null);
        }
    }

    public record LogoutRequest(String token) {
    }

    public record ValidateRequest(String token) {
    }

    public record ValidateResponse(boolean valid, String username, Long userId,
                                   List<String> roles, Instant expiresAt, String reason) {
    }

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                       @NotBlank @Size(min = 8, max = 72) String newPassword) {
    }
}
