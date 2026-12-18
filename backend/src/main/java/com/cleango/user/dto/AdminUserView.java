package com.cleango.user.dto;

import com.cleango.common.security.Role;
import com.cleango.user.domain.UserStatus;
import java.time.Instant;
import java.util.Set;

/** An account as the main administrator sees it in search and moderation. */
public record AdminUserView(
    Long id,
    String fullName,
    String phone,
    String email,
    Set<Role> roles,
    UserStatus status,
    Instant blockedUntil,
    String blockReason,
    Instant createdAt) {
}
