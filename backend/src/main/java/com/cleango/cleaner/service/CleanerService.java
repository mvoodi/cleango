package com.cleango.cleaner.service;

import com.cleango.cleaner.domain.CleanerProfile;
import com.cleango.cleaner.domain.CleanerProfileRepository;
import com.cleango.cleaner.dto.CleanerWorkInfo;
import com.cleango.cleaner.dto.StaffMember;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.Role;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Operations on cleaners that other modules (orders, companies, ratings) rely on. */
@Service
public class CleanerService {

  private final CleanerProfileRepository profiles;
  private final UserService userService;
  private final CleanerMapper mapper;
  private final Clock clock;

  public CleanerService(CleanerProfileRepository profiles, UserService userService,
      CleanerMapper mapper, Clock clock) {
    this.profiles = profiles;
    this.userService = userService;
    this.mapper = mapper;
    this.clock = clock;
  }

  /** Returns what decides whether the user may take orders, if the user has a profile. */
  @Transactional(readOnly = true)
  public Optional<CleanerWorkInfo> findWorkInfo(long userId) {
    return profiles.findById(userId).map(mapper::toWorkInfo);
  }

  /** Adds the user to a company's staff; the user becomes a cleaner of that company. */
  @Transactional
  public void joinCompany(long userId, long companyId) {
    Optional<CleanerProfile> existing = profiles.findById(userId);
    if (existing.isPresent()) {
      if (existing.get().getCompanyId() != null) {
        throw ApiException.conflict("company.alreadyInCompany");
      }
      existing.get().joinCompany(companyId);
    } else {
      profiles.save(CleanerProfile.forCompany(userId, companyId, clock.instant()));
    }
    userService.grantRole(userId, Role.CLEANER);
  }

  /**
   * Removes the cleaner from the company. A cleaner without an own approved application loses
   * the cleaner role, because nobody vouches for them any more.
   */
  @Transactional
  public void leaveCompany(long userId, long companyId) {
    CleanerProfile profile = profiles.findById(userId)
        .filter(found -> Long.valueOf(companyId).equals(found.getCompanyId()))
        .orElseThrow(() -> ApiException.notFound("company.staffNotFound"));
    profile.leaveCompany();
    if (!profile.isIndependentlyVerified()) {
      userService.revokeRole(userId, Role.CLEANER);
    }
  }

  /** Lists the cleaners of a company. */
  @Transactional(readOnly = true)
  public List<StaffMember> listStaff(long companyId) {
    List<CleanerProfile> staff = profiles.findByCompanyIdOrderByUserIdAsc(companyId);
    Map<Long, UserSummary> users = userService.getSummaries(
        staff.stream().map(CleanerProfile::getUserId).toList());
    return staff.stream().map(profile -> {
      UserSummary user = users.get(profile.getUserId());
      return new StaffMember(profile.getUserId(), user.fullName(), user.phone(),
          profile.isOnline(), profile.getRating(), profile.getRatingCount(),
          profile.getCompletedOrders());
    }).toList();
  }

  /** Counts a finished order in the cleaner's statistics. */
  @Transactional
  public void registerCompletedOrder(long userId) {
    find(userId).registerCompletedOrder();
  }

  /** Counts a refusal of an accepted order; it lowers the cleaner's reliability. */
  @Transactional
  public void registerDecline(long userId) {
    find(userId).registerDecline();
  }

  /** Stores a recalculated rating. */
  @Transactional
  public void updateRating(long userId, BigDecimal average, int count) {
    find(userId).updateRating(average, count);
  }

  private CleanerProfile find(long userId) {
    return profiles.findById(userId)
        .orElseThrow(() -> ApiException.notFound("cleaner.notFound"));
  }
}
