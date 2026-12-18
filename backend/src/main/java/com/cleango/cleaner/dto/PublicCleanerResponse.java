package com.cleango.cleaner.dto;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/** A cleaner as a client sees them when choosing a performer. */
public record PublicCleanerResponse(
    Long id,
    String fullName,
    UUID photoFileId,
    String district,
    int experienceYears,
    String about,
    Set<Long> serviceTypeIds,
    BigDecimal rating,
    int ratingCount,
    int completedOrders,
    boolean online) {
}
