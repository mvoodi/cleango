package com.cleango.catalog.dto;

import java.math.BigDecimal;

/** An extra option of a service. */
public record ServiceOptionResponse(
    Long id, String name, BigDecimal price, int extraMinutes, boolean active) {
}
