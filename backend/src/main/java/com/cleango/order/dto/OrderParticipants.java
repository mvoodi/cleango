package com.cleango.order.dto;

import com.cleango.order.domain.OrderStatus;
import java.time.Instant;

/** Who took part in an order and when it was finished; used by the rating module. */
public record OrderParticipants(
    Long orderId, String number, String serviceName, OrderStatus status, Long clientId,
    Long cleanerId, Instant completedAt) {
}
