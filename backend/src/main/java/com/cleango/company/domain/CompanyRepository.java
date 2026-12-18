package com.cleango.company.domain;

import com.cleango.common.domain.VerificationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to companies. */
public interface CompanyRepository extends JpaRepository<Company, Long> {

  Optional<Company> findByOwnerId(Long ownerId);

  Page<Company> findByVerificationStatusOrderBySubmittedAtAsc(
      VerificationStatus status, Pageable pageable);

  List<Company> findByVerificationStatusAndBlockedFalseOrderByNameAsc(VerificationStatus status);

  long countByVerificationStatus(VerificationStatus status);
}
