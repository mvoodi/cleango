package com.cleango.auth.dto;

/** Which contacts are confirmed; tokens are present once both are. */
public record VerificationResponse(
    boolean phoneVerified, boolean emailVerified, TokenResponse tokens) {
}
