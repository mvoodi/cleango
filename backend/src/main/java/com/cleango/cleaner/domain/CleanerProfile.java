package com.cleango.cleaner.domain;

import com.cleango.common.domain.VerificationStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Work profile of a cleaner. An independent cleaner passes a manual identity check; a company
 * cleaner works for the company that invited them and needs no own check.
 */
@Getter
@Entity
@Table(name = "cleaner_profiles")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CleanerProfile {

  @Id
  @Column(name = "user_id")
  private Long userId;

  @Column(name = "company_id")
  private Long companyId;

  @Column(name = "birth_date")
  private LocalDate birthDate;

  @Column(name = "photo_file")
  private UUID photoFileId;

  private String district;

  @Column(name = "experience_years", nullable = false)
  private int experienceYears;

  private String schedule;

  private String about;

  @Column(name = "personal_id_number")
  private String personalIdNumber;

  @Column(name = "id_card_front_file")
  private UUID idCardFrontFileId;

  @Column(name = "id_card_back_file")
  private UUID idCardBackFileId;

  @Column(name = "selfie_file")
  private UUID selfieFileId;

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
  private boolean online;

  private BigDecimal rating;

  @Column(name = "rating_count", nullable = false)
  private int ratingCount;

  @Column(name = "completed_orders", nullable = false)
  private int completedOrders;

  @Column(name = "declined_orders", nullable = false)
  private int declinedOrders;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "cleaner_service_types", joinColumns = @JoinColumn(name = "cleaner_id"))
  @Column(name = "service_type_id")
  private Set<Long> serviceTypeIds = new HashSet<>();

  /** Questionnaire of an independent cleaner (step 1 "about me" and step 2 "passport"). */
  public record Application(LocalDate birthDate, UUID photoFileId, String district,
      Set<Long> serviceTypeIds, int experienceYears, String schedule, String about,
      String personalIdNumber, UUID idCardFrontFileId, UUID idCardBackFileId,
      UUID selfieFileId) {
  }

  /** Starts an independent cleaner's profile with an application waiting for review. */
  public static CleanerProfile apply(long userId, Application application, Instant now) {
    CleanerProfile profile = new CleanerProfile();
    profile.userId = userId;
    profile.createdAt = now;
    profile.submit(application, now);
    return profile;
  }

  /** Creates the profile of a cleaner who joined a company and has no own application. */
  public static CleanerProfile forCompany(long userId, long companyId, Instant now) {
    CleanerProfile profile = new CleanerProfile();
    profile.userId = userId;
    profile.companyId = companyId;
    profile.verificationStatus = VerificationStatus.NOT_SUBMITTED;
    profile.submittedAt = now;
    profile.createdAt = now;
    return profile;
  }

  /** Sends a new or corrected application; it goes back to the review queue. */
  public void submit(Application application, Instant now) {
    birthDate = application.birthDate();
    photoFileId = application.photoFileId();
    district = application.district();
    serviceTypeIds.clear();
    serviceTypeIds.addAll(application.serviceTypeIds());
    experienceYears = application.experienceYears();
    schedule = application.schedule();
    about = application.about();
    personalIdNumber = application.personalIdNumber();
    idCardFrontFileId = application.idCardFrontFileId();
    idCardBackFileId = application.idCardBackFileId();
    selfieFileId = application.selfieFileId();
    verificationStatus = VerificationStatus.PENDING;
    rejectReason = null;
    submittedAt = now;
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

  public void joinCompany(long newCompanyId) {
    companyId = newCompanyId;
  }

  public void leaveCompany() {
    companyId = null;
    online = false;
  }

  public boolean isIndependentlyVerified() {
    return verificationStatus == VerificationStatus.APPROVED;
  }

  /** May take orders from the open feed: verified and not working for a company. */
  public boolean mayTakeFeedOrders() {
    return companyId == null && isIndependentlyVerified();
  }

  /** May work at all: either verified as independent or a member of a company. */
  public boolean mayWork() {
    return companyId != null || isIndependentlyVerified();
  }

  public void setOnline(boolean online) {
    this.online = online;
  }

  public void updateRating(BigDecimal average, int count) {
    rating = average;
    ratingCount = count;
  }

  public void registerCompletedOrder() {
    completedOrders++;
  }

  public void registerDecline() {
    declinedOrders++;
  }
}
