package com.cleango.common.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to the action journal. */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

  Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
