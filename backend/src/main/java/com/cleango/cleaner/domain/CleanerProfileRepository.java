package com.cleango.cleaner.domain;

import com.cleango.common.domain.VerificationStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Access to cleaner profiles. */
public interface CleanerProfileRepository extends JpaRepository<CleanerProfile, Long> {

  Page<CleanerProfile> findByVerificationStatusOrderBySubmittedAtAsc(
      VerificationStatus status, Pageable pageable);

  List<CleanerProfile> findByCompanyIdOrderByUserIdAsc(Long companyId);

  /** Independent verified cleaners a client may choose for an order. */
  @Query("""
      select distinct c from CleanerProfile c left join c.serviceTypeIds s
      where c.companyId is null and c.verificationStatus = 'APPROVED'
        and (:district is null or c.district = :district)
        and (:serviceTypeId is null or s = :serviceTypeId)
      order by c.rating desc nulls last, c.completedOrders desc
      """)
  List<CleanerProfile> findPublic(@Param("district") String district,
      @Param("serviceTypeId") Long serviceTypeId);

  long countByVerificationStatus(VerificationStatus status);
}
