package com.cleango.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** A new or edited service option. */
public record ServiceOptionRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal price,
    @Min(0) int extraMinutes) {
}
