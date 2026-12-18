package com.cleango.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Client registration form. */
public record RegisterRequest(
    @NotBlank @Size(max = 150) String fullName,
    @NotBlank @Size(max = 20) String phone,
    @NotBlank @Email @Size(max = 255) String email,
    @NotBlank @Size(min = 8, max = 72) String password,
    @AssertTrue(message = "{consent.required}") boolean personalDataConsent) {
}
