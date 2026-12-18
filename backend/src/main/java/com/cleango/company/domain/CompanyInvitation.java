package com.cleango.company.domain;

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

/** A company asks a registered user to join its staff; the user has to agree. */
@Getter
@Entity
@Table(name = "company_invitations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanyInvitation extends BaseEntity {

  @Column(name = "company_id", nullable = false)
  private Long companyId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private InvitationStatus status;

  @Column(name = "responded_at")
  private Instant respondedAt;

  public CompanyInvitation(Long companyId, Long userId) {
    this.companyId = companyId;
    this.userId = userId;
    this.status = InvitationStatus.PENDING;
  }

  public boolean isPending() {
    return status == InvitationStatus.PENDING;
  }

  public void accept(Instant now) {
    status = InvitationStatus.ACCEPTED;
    respondedAt = now;
  }

  public void decline(Instant now) {
    status = InvitationStatus.DECLINED;
    respondedAt = now;
  }
}
