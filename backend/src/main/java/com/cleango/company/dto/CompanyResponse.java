package com.cleango.company.dto;

import com.cleango.common.domain.VerificationStatus;
import com.cleango.company.domain.LegalForm;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Full company card for its administrator and for the main administrator. */
public record CompanyResponse(
    Long id,
    Long ownerId,
    String ownerName,
    String ownerPhone,
    LegalForm legalForm,
    String name,
    String inn,
    String okpo,
    String registrationNumber,
    String legalAddress,
    String directorName,
    String contactPerson,
    String contactPhone,
    String serviceArea,
    String licenseNumber,
    LocalDate licenseValidUntil,
    String bankName,
    String bankAccount,
    String bankBik,
    UUID registrationCertificateFileId,
    UUID licenseFileId,
    VerificationStatus verificationStatus,
    String rejectReason,
    Instant submittedAt,
    Instant reviewedAt,
    boolean blocked,
    String blockReason) {
}
