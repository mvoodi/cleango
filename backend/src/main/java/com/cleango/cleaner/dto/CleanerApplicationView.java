package com.cleango.cleaner.dto;

import com.cleango.common.domain.VerificationStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/** An application as the main administrator reviews it, with the identity documents. */
public record CleanerApplicationView(
    Long userId,
    String fullName,
    String phone,
    String email,
    LocalDate birthDate,
    UUID photoFileId,
    String district,
    Set<Long> serviceTypeIds,
    int experienceYears,
    String schedule,
    String about,
    String personalIdNumber,
    boolean personalIdMatchesBirthDate,
    UUID idCardFrontFileId,
    UUID idCardBackFileId,
    UUID selfieFileId,
    VerificationStatus verificationStatus,
    String rejectReason,
    Instant submittedAt,
    Instant reviewedAt) {
}
