package com.cleango.cleaner.dto;

import com.cleango.common.domain.VerificationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/** The cleaner's own work profile, including the state of the application. */
public record CleanerProfileResponse(
    Long userId,
    Long companyId,
    LocalDate birthDate,
    UUID photoFileId,
    String district,
    Set<Long> serviceTypeIds,
    int experienceYears,
    String schedule,
    String about,
    VerificationStatus verificationStatus,
    String rejectReason,
    Instant submittedAt,
    boolean online,
    BigDecimal rating,
    int ratingCount,
    int completedOrders,
    int declinedOrders,
    boolean mayTakeFeedOrders) {
}
