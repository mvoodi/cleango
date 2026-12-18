package com.cleango.admin.event;

import java.time.Instant;

/** An account was blocked or unblocked by the main administrator. */
public record AccountBlockChangedEvent(long userId, boolean blocked, String reason,
    Instant until) {
}
