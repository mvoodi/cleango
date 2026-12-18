package com.cleango.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Editable profile fields. */
public record UpdateProfileRequest(@NotBlank @Size(max = 150) String fullName) {
}
