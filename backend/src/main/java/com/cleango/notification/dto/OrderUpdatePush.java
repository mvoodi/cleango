package com.cleango.notification.dto;

import com.cleango.order.domain.OrderStatus;

/** Tells an open page that an order changed, so it reloads the order card. */
public record OrderUpdatePush(long orderId, String number, OrderStatus status, String kind) {
}
