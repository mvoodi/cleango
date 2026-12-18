package com.cleango.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** A new or edited catalog entry. */
public record ServiceTypeRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Size(max = 1000) String description,
    @NotEmpty List<@NotBlank @Size(max = 200) String> workScope,
    @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal basePrice,
    @Min(1) int includedArea,
    @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal pricePerSquareMeter,
    @Min(15) int durationMinutes,
    int sortOrder) {
}
