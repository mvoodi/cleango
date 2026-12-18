package com.cleango.company.dto;

import com.cleango.company.domain.LegalForm;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Company registration form: legal details, the head of the company, the license or permit and
 * bank details, plus scans of the registration certificate and the license.
 */
public record CompanyApplicationRequest(
    @NotNull LegalForm legalForm,
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Pattern(regexp = "\\d{14}", message = "{company.innFormat}") String inn,
    @NotBlank @Pattern(regexp = "\\d{8}", message = "{company.okpoFormat}") String okpo,
    @NotBlank @Size(max = 50) String registrationNumber,
    @NotBlank @Size(max = 255) String legalAddress,
    @NotBlank @Size(max = 150) String directorName,
    @NotBlank @Size(max = 150) String contactPerson,
    @NotBlank @Size(max = 20) String contactPhone,
    @NotBlank @Size(max = 255) String serviceArea,
    @NotBlank @Size(max = 50) String licenseNumber,
    @Future LocalDate licenseValidUntil,
    @NotBlank @Size(max = 150) String bankName,
    @NotBlank @Pattern(regexp = "\\d{16}", message = "{company.accountFormat}")
    String bankAccount,
    @NotBlank @Pattern(regexp = "\\d{6}", message = "{company.bikFormat}") String bankBik,
    @NotNull UUID registrationCertificateFileId,
    @NotNull UUID licenseFileId) {
}
