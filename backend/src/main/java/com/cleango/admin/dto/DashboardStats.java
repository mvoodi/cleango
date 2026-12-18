package com.cleango.admin.dto;

import com.cleango.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Platform figures for the period shown on the administrator's dashboard. */
public record DashboardStats(
    Instant from,
    Instant to,
    Map<OrderStatus, Long> ordersByStatus,
    long totalOrders,
    long newUsers,
    BigDecimal averageRating,
    long pendingCleanerApplications,
    long pendingCompanyApplications) {
}
