package com.cleango.cleaner.dto;

import java.math.BigDecimal;

/** A cleaner of a company as the company administrator sees them. */
public record StaffMember(
    Long userId,
    String fullName,
    String phone,
    boolean online,
    BigDecimal rating,
    int ratingCount,
    int completedOrders) {
}
