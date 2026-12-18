package com.cleango.support.dto;

import java.time.Instant;

/** A chat message; {@code fromSupport} tells the interface on which side to draw it. */
public record TicketMessageView(
    Long id, Long authorId, String authorName, boolean fromSupport, String text,
    boolean internal, Instant createdAt) {
}
