package com.cleango.order.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Work statistics of a cleaner for a period. */
public record CleanerStats(
    Instant from, Instant to, long completedOrders, BigDecimal earnings) {
}
