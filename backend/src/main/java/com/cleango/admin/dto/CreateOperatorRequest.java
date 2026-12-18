package com.cleango.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A new support operator account created by the main administrator. */
public record CreateOperatorRequest(
    @NotBlank @Size(max = 150) String fullName,
    @NotBlank @Size(max = 20) String phone,
    @NotBlank @Email @Size(max = 150) String email,
    @NotBlank @Size(min = 8, max = 72) String password) {
}
