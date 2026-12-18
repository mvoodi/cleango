package com.cleango.user.service;

import com.cleango.common.error.ApiException;
import com.cleango.common.security.Role;
import com.cleango.common.text.PhoneNumbers;
import com.cleango.common.web.PageResponse;
import com.cleango.user.domain.User;
import com.cleango.user.domain.UserRepository;
import com.cleango.user.domain.UserStatus;
import com.cleango.user.dto.AdminUserView;
import com.cleango.user.dto.ProfileResponse;
import com.cleango.user.dto.UserSummary;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public operations on accounts, used by controllers and by other modules. */
@Service
public class UserService {

  private final UserRepository users;
  private final UserMapper mapper;
  private final Clock clock;

  public UserService(UserRepository users, UserMapper mapper, Clock clock) {
    this.users = users;
    this.mapper = mapper;
    this.clock = clock;
  }

  /** Returns the profile of the user. */
  @Transactional(readOnly = true)
  public ProfileResponse getProfile(long userId) {
    return mapper.toProfile(find(userId));
  }

  /** Changes the display name of the user. */
  @Transactional
  public ProfileResponse rename(long userId, String fullName) {
    User user = find(userId);
    user.rename(fullName.trim());
    return mapper.toProfile(user);
  }

  /** Returns the short view of an account. */
  @Transactional(readOnly = true)
  public UserSummary getSummary(long userId) {
    return mapper.toSummary(find(userId));
  }

  /** Returns short views of several accounts at once, keyed by id. */
  @Transactional(readOnly = true)
  public Map<Long, UserSummary> getSummaries(Collection<Long> userIds) {
    return users.findAllById(userIds).stream()
        .collect(Collectors.toMap(User::getId, mapper::toSummary));
  }

  /** Finds an account by phone or e-mail, for example to invite it into a company. */
  @Transactional(readOnly = true)
  public Optional<UserSummary> findByLogin(String login) {
    return users.findByLogin(normalizeLogin(login)).map(mapper::toSummary);
  }

  /** Adds a role to the account. */
  @Transactional
  public void grantRole(long userId, Role role) {
    find(userId).grantRole(role);
  }

  /** Removes a role from the account. */
  @Transactional
  public void revokeRole(long userId, Role role) {
    find(userId).revokeRole(role);
  }

  /** Stores a recalculated client rating. */
  @Transactional
  public void updateClientRating(long userId, BigDecimal average, int count) {
    find(userId).updateClientRating(average, count);
  }

  /**
   * Blocks the account.
   *
   * @param until end of a temporary block, or {@code null} for a permanent one
   */
  @Transactional
  public AdminUserView block(long userId, String reason, Instant until) {
    User user = find(userId);
    if (user.getRoles().contains(Role.ADMIN)) {
      throw ApiException.conflict("user.cannotBlockAdmin");
    }
    if (until != null && !until.isAfter(clock.instant())) {
      throw ApiException.badRequest("user.blockUntilInPast");
    }
    user.block(reason, until);
    return mapper.toAdminView(user);
  }

  /** Lifts a block. */
  @Transactional
  public AdminUserView unblock(long userId) {
    User user = find(userId);
    user.unblock();
    return mapper.toAdminView(user);
  }

  /** Lifts every temporary block whose time is over. Returns how many accounts were unblocked. */
  @Transactional
  public int liftExpiredBlocks() {
    var expired = users.findExpiredBlocks(clock.instant());
    expired.forEach(User::unblock);
    return expired.size();
  }

  /** Searches accounts by name, phone or e-mail, role and status. */
  @Transactional(readOnly = true)
  public PageResponse<AdminUserView> search(
      String query, Role role, UserStatus status, int page, int size) {
    String text = query == null || query.isBlank() ? null : query.trim();
    var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    return PageResponse.of(users.search(text, role, status, pageable), mapper::toAdminView);
  }

  /** Returns an account for the administrator. */
  @Transactional(readOnly = true)
  public AdminUserView getAdminView(long userId) {
    return mapper.toAdminView(find(userId));
  }

  /** Counts accounts registered in the period. */
  @Transactional(readOnly = true)
  public long countRegisteredBetween(Instant from, Instant to) {
    return users.countByCreatedAtBetween(from, to);
  }

  static String normalizeLogin(String login) {
    String trimmed = login.trim();
    return trimmed.contains("@") ? trimmed.toLowerCase() : PhoneNumbers.normalize(trimmed);
  }

  private User find(long userId) {
    return users.findById(userId)
        .filter(user -> user.getDeletedAt() == null)
        .orElseThrow(() -> ApiException.notFound("user.notFound"));
  }
}
