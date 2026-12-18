package com.cleango.support.event;

import java.util.Set;

/** A new visible message appeared in a ticket; recipients should be told. */
public record TicketMessagePostedEvent(
    long ticketId, String subject, Long authorId, Set<Long> recipientIds) {
}
