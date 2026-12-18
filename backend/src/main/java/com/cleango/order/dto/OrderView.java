package com.cleango.order.dto;

import com.cleango.order.domain.CancelledBy;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Full order card. Address and phones are shown only to those allowed to see them. */
public record OrderView(
    Long id,
    String number,
    OrderStatus status,
    Long serviceTypeId,
    String serviceName,
    int areaSquareMeters,
    List<OrderOptionView> options,
    BigDecimal basePrice,
    BigDecimal extraAreaPrice,
    BigDecimal optionsPrice,
    BigDecimal price,
    Instant scheduledAt,
    int durationMinutes,
    String district,
    String street,
    String apartment,
    boolean addressHidden,
    String comment,
    PerformerChoice targetType,
    OrderParty client,
    OrderParty cleaner,
    Long companyId,
    String companyName,
    String cancelReason,
    CancelledBy cancelledBy,
    boolean cancellableByClient,
    Instant acceptedAt,
    Instant completedAt,
    Instant createdAt,
    List<StatusChangeView> history) {
}
