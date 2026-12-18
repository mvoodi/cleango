package com.cleango.order.dto;

import com.cleango.order.domain.PerformerChoice;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * An order as a cleaner sees it before accepting: district instead of the address and no
 * client phone.
 */
public record FeedItem(
    Long id,
    String number,
    Long serviceTypeId,
    String serviceName,
    int areaSquareMeters,
    List<String> options,
    Instant scheduledAt,
    int durationMinutes,
    String district,
    BigDecimal price,
    String comment,
    BigDecimal clientRating,
    PerformerChoice targetType) {
}
