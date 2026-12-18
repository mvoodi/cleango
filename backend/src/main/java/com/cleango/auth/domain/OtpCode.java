package com.cleango.auth.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A one-time code. Only its hash is stored, like a password. */
@Getter
@Entity
@Table(name = "otp_codes")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OtpCode extends BaseEntity {

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OtpPurpose purpose;

  @Column(name = "code_hash", nullable = false)
  private String codeHash;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(nullable = false)
  private int attempts;

  @Column(nullable = false)
  private boolean used;

  public OtpCode(Long userId, OtpPurpose purpose, String codeHash, Instant expiresAt) {
    this.userId = userId;
    this.purpose = purpose;
    this.codeHash = codeHash;
    this.expiresAt = expiresAt;
  }

  /** A code can be tried while it is unused, not expired and has attempts left. */
  public boolean isUsableAt(Instant moment, int maxAttempts) {
    return !used && expiresAt.isAfter(moment) && attempts < maxAttempts;
  }

  public void registerAttempt() {
    attempts++;
  }

  public void markUsed() {
    used = true;
  }
}
