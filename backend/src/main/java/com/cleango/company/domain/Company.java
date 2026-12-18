package com.cleango.company.domain;

import com.cleango.common.domain.BaseEntity;
import com.cleango.common.domain.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A cleaning company. It receives orders only after the main administrator has checked its
 * registration documents and license.
 */
@Getter
@Entity
@Table(name = "companies")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Company extends BaseEntity {

  @Column(name = "owner_id", nullable = false, unique = true)
  private Long ownerId;

  @Enumerated(EnumType.STRING)
  @Column(name = "legal_form", nullable = false)
  private LegalForm legalForm;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private String inn;

  @Column(nullable = false)
  private String okpo;

  @Column(name = "registration_number", nullable = false)
  private String registrationNumber;

  @Column(name = "legal_address", nullable = false)
  private String legalAddress;

  @Column(name = "director_name", nullable = false)
  private String directorName;

  @Column(name = "contact_person", nullable = false)
  private String contactPerson;

  @Column(name = "contact_phone", nullable = false)
  private String contactPhone;

  @Column(name = "service_area", nullable = false)
  private String serviceArea;

  @Column(name = "license_number", nullable = false)
  private String licenseNumber;

  @Column(name = "license_valid_until")
  private LocalDate licenseValidUntil;

  @Column(name = "bank_name", nullable = false)
  private String bankName;

  @Column(name = "bank_account", nullable = false)
  private String bankAccount;

  @Column(name = "bank_bik", nullable = false)
  private String bankBik;

  @Column(name = "registration_certificate_file", nullable = false)
  private UUID registrationCertificateFileId;

  @Column(name = "license_file", nullable = false)
  private UUID licenseFileId;

  @Enumerated(EnumType.STRING)
  @Column(name = "verification_status", nullable = false)
  private VerificationStatus verificationStatus;

  @Column(name = "reject_reason")
  private String rejectReason;

  @Column(name = "submitted_at", nullable = false)
  private Instant submittedAt;

  @Column(name = "reviewed_at")
  private Instant reviewedAt;

  @Column(name = "reviewed_by")
  private Long reviewedBy;

  @Column(nullable = false)
  private boolean blocked;

  @Column(name = "block_reason")
  private String blockReason;

  /** Registration data and documents from the company application form. */
  public record Details(LegalForm legalForm, String name, String inn, String okpo,
      String registrationNumber, String legalAddress, String directorName,
      String contactPerson, String contactPhone, String serviceArea, String licenseNumber,
      LocalDate licenseValidUntil, String bankName, String bankAccount, String bankBik,
      UUID registrationCertificateFileId, UUID licenseFileId) {
  }

  /** Creates a company application waiting for review. */
  public static Company apply(long ownerId, Details details, Instant now) {
    Company company = new Company();
    company.ownerId = ownerId;
    company.submit(details, now);
    return company;
  }

  /** Sends new or corrected data; the application goes back to the review queue. */
  public void submit(Details details, Instant now) {
    legalForm = details.legalForm();
    name = details.name();
    inn = details.inn();
    okpo = details.okpo();
    registrationNumber = details.registrationNumber();
    legalAddress = details.legalAddress();
    directorName = details.directorName();
    contactPerson = details.contactPerson();
    contactPhone = details.contactPhone();
    serviceArea = details.serviceArea();
    licenseNumber = details.licenseNumber();
    licenseValidUntil = details.licenseValidUntil();
    bankName = details.bankName();
    bankAccount = details.bankAccount();
    bankBik = details.bankBik();
    registrationCertificateFileId = details.registrationCertificateFileId();
    licenseFileId = details.licenseFileId();
    verificationStatus = VerificationStatus.PENDING;
    rejectReason = null;
    submittedAt = now;
  }

  /** Changes the contacts; the legal data stays as the administrator checked it. */
  public void changeContacts(String person, String phone, String area) {
    contactPerson = person;
    contactPhone = phone;
    serviceArea = area;
  }

  public void approve(long adminId, Instant now) {
    verificationStatus = VerificationStatus.APPROVED;
    rejectReason = null;
    reviewedBy = adminId;
    reviewedAt = now;
  }

  public void reject(long adminId, String reason, Instant now) {
    verificationStatus = VerificationStatus.REJECTED;
    rejectReason = reason;
    reviewedBy = adminId;
    reviewedAt = now;
  }

  public void block(String reason) {
    blocked = true;
    blockReason = reason;
  }

  public void unblock() {
    blocked = false;
    blockReason = null;
  }

  /** A company works with orders only when it is approved and not blocked. */
  public boolean isOperational() {
    return verificationStatus == VerificationStatus.APPROVED && !blocked;
  }
}
