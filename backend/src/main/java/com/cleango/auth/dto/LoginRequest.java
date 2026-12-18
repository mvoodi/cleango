package com.cleango.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Sign-in by phone or e-mail and password. */
public record LoginRequest(@NotBlank String login, @NotBlank String password) {
}
