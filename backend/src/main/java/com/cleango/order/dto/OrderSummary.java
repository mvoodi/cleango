package com.cleango.order.dto;

import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;
import java.math.BigDecimal;
import java.time.Instant;

/** A row of an order list. */
public record OrderSummary(
    Long id,
    String number,
    OrderStatus status,
    String serviceName,
    int areaSquareMeters,
    Instant scheduledAt,
    int durationMinutes,
    String district,
    BigDecimal price,
    PerformerChoice targetType,
    Long cleanerId,
    String cleanerName,
    Long companyId) {
}
