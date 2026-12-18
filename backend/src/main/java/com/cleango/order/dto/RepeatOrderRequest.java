package com.cleango.order.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** "Повторить заказ": the same order at a new time. */
public record RepeatOrderRequest(@NotNull @Future Instant scheduledAt) {
}
