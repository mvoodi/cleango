package com.cleango.support.dto;

import com.cleango.support.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;

/** A manual status change by an operator, for example closing the ticket. */
public record TicketStatusRequest(@NotNull TicketStatus status) {
}
