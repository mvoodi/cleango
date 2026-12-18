package com.cleango.auth.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Access to one-time codes. */
public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

  Optional<OtpCode> findFirstByUserIdAndPurposeOrderByCreatedAtDesc(
      Long userId, OtpPurpose purpose);

  /** Invalidates older codes when a new one is sent, so only the last code works. */
  @Modifying
  @Query("update OtpCode c set c.used = true where c.userId = :userId and c.purpose = :purpose")
  void invalidateAll(@Param("userId") Long userId, @Param("purpose") OtpPurpose purpose);
}
