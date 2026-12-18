package com.cleango.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Request for a new token pair. */
public record RefreshRequest(@NotBlank String refreshToken) {
}
