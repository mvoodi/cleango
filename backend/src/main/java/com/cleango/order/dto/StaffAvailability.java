package com.cleango.order.dto;

import java.math.BigDecimal;

/** A company cleaner and whether they are free at the time of a given order. */
public record StaffAvailability(
    Long userId, String fullName, boolean online, BigDecimal rating, int completedOrders,
    boolean busy) {
}
