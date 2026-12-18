package com.cleango.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Start of password recovery. */
public record ForgotPasswordRequest(@NotBlank @Email String email) {
}
