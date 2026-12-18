package com.cleango.auth.dto;

import jakarta.validation.constraints.NotNull;

/** Asks how the phone of a new account is to be confirmed. */
public record PhoneVerificationRequest(@NotNull Long userId) {
}
