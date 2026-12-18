package com.cleango.support.dto;

import com.cleango.support.domain.TicketStatus;
import java.time.Instant;

/** A row of a ticket list. */
public record TicketSummary(
    Long id,
    String subject,
    TicketStatus status,
    Long orderId,
    String orderNumber,
    Long authorId,
    String authorName,
    Long assigneeId,
    String assigneeName,
    boolean escalated,
    Instant createdAt,
    Instant updatedAt) {
}
