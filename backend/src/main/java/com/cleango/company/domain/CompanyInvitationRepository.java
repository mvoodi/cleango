package com.cleango.company.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to staff invitations. */
public interface CompanyInvitationRepository extends JpaRepository<CompanyInvitation, Long> {

  List<CompanyInvitation> findByUserIdAndStatusOrderByCreatedAtDesc(
      Long userId, InvitationStatus status);

  List<CompanyInvitation> findByCompanyIdOrderByCreatedAtDesc(Long companyId);

  boolean existsByCompanyIdAndUserIdAndStatus(Long companyId, Long userId, InvitationStatus status);
}
