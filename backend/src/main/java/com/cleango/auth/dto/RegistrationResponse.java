package com.cleango.auth.dto;

/** Result of registration: codes were sent, the client must enter them. */
public record RegistrationResponse(
    Long userId, String phone, String email, long codeValidMinutes) {
}
