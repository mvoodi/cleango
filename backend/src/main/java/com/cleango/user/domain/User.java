package com.cleango.user.domain;

import com.cleango.common.domain.BaseEntity;
import com.cleango.common.security.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A person's account. One account may hold several roles, for example client and cleaner. */
@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

  @Column(nullable = false, unique = true)
  private String phone;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Column(name = "full_name", nullable = false)
  private String fullName;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private UserStatus status;

  @Column(name = "phone_verified", nullable = false)
  private boolean phoneVerified;

  @Column(name = "email_verified", nullable = false)
  private boolean emailVerified;

  @Column(name = "blocked_until")
  private Instant blockedUntil;

  @Column(name = "block_reason")
  private String blockReason;

  @Column(name = "client_rating")
  private BigDecimal clientRating;

  @Column(name = "client_rating_count", nullable = false)
  private int clientRatingCount;

  @Column(name = "personal_data_consent_at", nullable = false)
  private Instant personalDataConsentAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
  @Enumerated(EnumType.STRING)
  @Column(name = "role", nullable = false)
  private Set<Role> roles = EnumSet.noneOf(Role.class);

  /** Creates a client account that still has to confirm its phone and e-mail. */
  public static User registerClient(String phone, String email, String passwordHash,
      String fullName, Instant consentGivenAt) {
    User user = new User();
    user.phone = phone;
    user.email = email;
    user.passwordHash = passwordHash;
    user.fullName = fullName;
    user.personalDataConsentAt = consentGivenAt;
    user.status = UserStatus.PENDING_VERIFICATION;
    user.roles.add(Role.CLIENT);
    return user;
  }

  /** Creates a staff account (support operator or main admin) that needs no confirmation. */
  public static User createStaff(String phone, String email, String passwordHash,
      String fullName, Role role, Instant now) {
    User user = registerClient(phone, email, passwordHash, fullName, now);
    user.roles.clear();
    user.roles.add(role);
    user.phoneVerified = true;
    user.emailVerified = true;
    user.status = UserStatus.ACTIVE;
    return user;
  }

  public void confirmPhone() {
    phoneVerified = true;
    activateIfVerified();
  }

  public void confirmEmail() {
    emailVerified = true;
    activateIfVerified();
  }

  /**
   * Blocks the account.
   *
   * @param until end of a temporary block, or {@code null} for a permanent one
   */
  public void block(String reason, Instant until) {
    status = UserStatus.BLOCKED;
    blockReason = reason;
    blockedUntil = until;
  }

  public void unblock() {
    status = UserStatus.ACTIVE;
    blockReason = null;
    blockedUntil = null;
  }

  /** True if the account is blocked at the given moment; an expired block no longer counts. */
  public boolean isBlockedAt(Instant moment) {
    return status == UserStatus.BLOCKED && (blockedUntil == null || blockedUntil.isAfter(moment));
  }

  public boolean isActiveAt(Instant moment) {
    return status == UserStatus.ACTIVE
        || (status == UserStatus.BLOCKED && !isBlockedAt(moment));
  }

  public void grantRole(Role role) {
    roles.add(role);
  }

  public void revokeRole(Role role) {
    roles.remove(role);
  }

  public void changePassword(String newPasswordHash) {
    passwordHash = newPasswordHash;
  }

  public void rename(String newFullName) {
    fullName = newFullName;
  }

  public void updateClientRating(BigDecimal average, int count) {
    clientRating = average;
    clientRatingCount = count;
  }

  private void activateIfVerified() {
    if (phoneVerified && emailVerified && status == UserStatus.PENDING_VERIFICATION) {
      status = UserStatus.ACTIVE;
    }
  }
}
