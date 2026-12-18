package com.cleango.order.dto;

import com.cleango.order.domain.OrderStatus;
import java.time.Instant;

/** One line of the order history. */
public record StatusChangeView(
    OrderStatus fromStatus, OrderStatus toStatus, String changedBy, String note,
    Instant changedAt) {
}
