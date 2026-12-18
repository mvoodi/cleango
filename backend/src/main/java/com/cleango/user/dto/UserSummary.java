package com.cleango.user.dto;

import java.math.BigDecimal;

/** Short public view of an account that other modules may use. */
public record UserSummary(
    Long id,
    String fullName,
    String phone,
    String email,
    BigDecimal clientRating,
    int clientRatingCount) {
}
