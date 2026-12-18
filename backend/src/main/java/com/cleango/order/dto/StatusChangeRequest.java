package com.cleango.order.dto;

import com.cleango.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

/** The next status a cleaner moves the order to: EN_ROUTE, IN_PROGRESS or COMPLETED. */
public record StatusChangeRequest(@NotNull OrderStatus status) {
}
