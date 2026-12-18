package com.cleango.user.dto;

import com.cleango.user.domain.UserStatus;
import java.time.Instant;

/** What the sign-in process needs to know about an account. */
public record AccountState(
    Long id,
    String phone,
    String email,
    UserStatus status,
    boolean phoneVerified,
    boolean emailVerified,
    String blockReason,
    Instant blockedUntil) {
}
