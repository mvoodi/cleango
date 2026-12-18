package com.cleango.company.dto;

import java.math.BigDecimal;

/** A company as a client sees it when choosing a performer. */
public record PublicCompanyResponse(
    Long id,
    String name,
    String serviceArea,
    int cleanersCount,
    BigDecimal rating,
    int completedOrders) {
}
