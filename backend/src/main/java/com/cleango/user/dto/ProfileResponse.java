package com.cleango.user.dto;

import com.cleango.common.security.Role;
import java.math.BigDecimal;
import java.util.Set;

/** The signed-in user's own profile. */
public record ProfileResponse(
    Long id,
    String fullName,
    String phone,
    String email,
    Set<Role> roles,
    BigDecimal clientRating,
    int clientRatingCount) {
}
