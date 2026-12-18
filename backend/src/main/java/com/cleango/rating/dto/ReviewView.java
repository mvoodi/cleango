package com.cleango.rating.dto;

import java.time.Instant;

/** A review as others see it; the author is shown by first name only. */
public record ReviewView(
    Long id, int score, String comment, String authorName, String serviceName,
    Instant createdAt) {
}
