package com.cleango.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A new or edited saved address. */
public record AddressRequest(
    @NotBlank @Size(max = 50) String label,
    @NotBlank @Size(max = 100) String district,
    @NotBlank @Size(max = 255) String street,
    @Size(max = 50) String apartment) {
}
