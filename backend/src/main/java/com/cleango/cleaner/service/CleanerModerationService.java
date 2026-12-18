package com.cleango.cleaner.service;

import com.cleango.cleaner.domain.CleanerProfile;
import com.cleango.cleaner.domain.CleanerProfileRepository;
import com.cleango.cleaner.domain.PersonalIdNumber;
import com.cleango.cleaner.dto.CleanerApplicationView;
import com.cleango.cleaner.event.CleanerApplicationReviewedEvent;
import com.cleango.common.audit.AuditAction;
import com.cleango.common.audit.AuditService;
import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.Role;
import com.cleango.common.web.PageResponse;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.time.Clock;
import java.util.Map;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manual review of independent cleaner applications by the main administrator. */
@Service
public class CleanerModerationService {

  private static final String TARGET = "CLEANER";

  private final CleanerProfileRepository profiles;
  private final UserService userService;
  private final AuditService audit;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public CleanerModerationService(CleanerProfileRepository profiles, UserService userService,
      AuditService audit, ApplicationEventPublisher events, Clock clock) {
    this.profiles = profiles;
    this.userService = userService;
    this.audit = audit;
    this.events = events;
    this.clock = clock;
  }

  /** Lists applications in the given state, oldest first, so none waits forever. */
  @Transactional(readOnly = true)
  public PageResponse<CleanerApplicationView> list(VerificationStatus status, int page, int size) {
    Page<CleanerProfile> result = profiles.findByVerificationStatusOrderBySubmittedAtAsc(
        status, PageRequest.of(page, size));
    Map<Long, UserSummary> owners = userService.getSummaries(
        result.getContent().stream().map(CleanerProfile::getUserId).toList());
    return PageResponse.of(result, profile -> toView(profile, owners.get(profile.getUserId())));
  }

  /** Returns one application with links to its document photos. */
  @Transactional(readOnly = true)
  public CleanerApplicationView get(long userId) {
    CleanerProfile profile = find(userId);
    return toView(profile, userService.getSummary(userId));
  }

  /** Approves the application: the user gets the cleaner role and may take orders. */
  @Transactional
  public CleanerApplicationView approve(long adminId, long userId) {
    CleanerProfile profile = findPending(userId);
    profile.approve(adminId, clock.instant());
    userService.grantRole(userId, Role.CLEANER);
    audit.record(adminId, AuditAction.CLEANER_APPROVED, TARGET, userId, null);
    events.publishEvent(new CleanerApplicationReviewedEvent(userId, true, null));
    return toView(profile, userService.getSummary(userId));
  }

  /** Rejects the application with a reason the applicant will see. */
  @Transactional
  public CleanerApplicationView reject(long adminId, long userId, String reason) {
    CleanerProfile profile = findPending(userId);
    profile.reject(adminId, reason, clock.instant());
    audit.record(adminId, AuditAction.CLEANER_REJECTED, TARGET, userId, reason);
    events.publishEvent(new CleanerApplicationReviewedEvent(userId, false, reason));
    return toView(profile, userService.getSummary(userId));
  }

  /** Counts applications waiting for review. */
  @Transactional(readOnly = true)
  public long countPending() {
    return profiles.countByVerificationStatus(VerificationStatus.PENDING);
  }

  private CleanerProfile findPending(long userId) {
    CleanerProfile profile = find(userId);
    if (profile.getVerificationStatus() != VerificationStatus.PENDING) {
      throw ApiException.conflict("moderation.notPending");
    }
    return profile;
  }

  private CleanerProfile find(long userId) {
    return profiles.findById(userId)
        .orElseThrow(() -> ApiException.notFound("cleaner.notFound"));
  }

  private CleanerApplicationView toView(CleanerProfile profile, UserSummary owner) {
    return new CleanerApplicationView(profile.getUserId(), owner.fullName(), owner.phone(),
        owner.email(), profile.getBirthDate(), profile.getPhotoFileId(), profile.getDistrict(),
        Set.copyOf(profile.getServiceTypeIds()), profile.getExperienceYears(),
        profile.getSchedule(), profile.getAbout(), profile.getPersonalIdNumber(),
        PersonalIdNumber.matchesBirthDate(profile.getPersonalIdNumber(), profile.getBirthDate()),
        profile.getIdCardFrontFileId(), profile.getIdCardBackFileId(), profile.getSelfieFileId(),
        profile.getVerificationStatus(), profile.getRejectReason(), profile.getSubmittedAt(),
        profile.getReviewedAt());
  }
}
