package com.cleango.catalog.dto;

import java.math.BigDecimal;
import java.util.List;

/** A catalog entry with its scope of work and options. */
public record ServiceTypeResponse(
    Long id,
    String name,
    String description,
    List<String> workScope,
    BigDecimal basePrice,
    int includedArea,
    BigDecimal pricePerSquareMeter,
    int durationMinutes,
    int sortOrder,
    boolean active,
    List<ServiceOptionResponse> options) {
}
