package ru.mirea.museum.backend.dto.auth;

public record TokenResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        boolean passwordChangeRequired
) {
}
