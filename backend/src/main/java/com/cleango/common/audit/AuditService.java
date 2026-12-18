package com.cleango.common.audit;

import com.cleango.common.web.PageResponse;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Writes and reads the journal of staff actions. */
@Service
public class AuditService {

  private final AuditLogRepository journal;

  public AuditService(AuditLogRepository journal) {
    this.journal = journal;
  }

  /** A journal record as shown to the administrator. */
  public record AuditEntry(Long id, Long actorId, AuditAction action, String targetType,
      Long targetId, String details, Instant createdAt) {
  }

  /** Records an action in the same transaction as the action itself. */
  @Transactional
  public void record(long actorId, AuditAction action, String targetType, Long targetId,
      String details) {
    journal.save(new AuditLog(actorId, action, targetType, targetId, details));
  }

  /** Returns the newest records first. */
  @Transactional(readOnly = true)
  public PageResponse<AuditEntry> list(int page, int size) {
    return PageResponse.of(journal.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)),
        log -> new AuditEntry(log.getId(), log.getActorId(), log.getAction(),
            log.getTargetType(), log.getTargetId(), log.getDetails(), log.getCreatedAt()));
  }
}
