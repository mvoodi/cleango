package com.cleango.auth.dto;

/** Access and refresh tokens. */
public record TokenResponse(String accessToken, String refreshToken, long expiresInSeconds) {
}
