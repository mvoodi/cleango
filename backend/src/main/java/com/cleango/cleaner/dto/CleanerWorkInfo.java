package com.cleango.cleaner.dto;

import java.util.Set;

/** What the order module needs to decide whether a cleaner may take an order. */
public record CleanerWorkInfo(
    Long userId,
    Long companyId,
    boolean online,
    boolean mayWork,
    boolean mayTakeFeedOrders,
    String district,
    Set<Long> serviceTypeIds) {
}
