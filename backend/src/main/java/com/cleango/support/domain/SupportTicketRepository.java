package com.cleango.support.domain;

import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Access to support tickets. */
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

  @Query("""
      select t from SupportTicket t
      where :userId member of t.participantIds
      order by t.updatedAt desc
      """)
  Page<SupportTicket> findVisibleTo(@Param("userId") Long userId, Pageable pageable);

  @Query("""
      select t from SupportTicket t
      where t.status in :statuses and (:escalatedOnly = false or t.escalated = true)
      order by t.updatedAt desc
      """)
  Page<SupportTicket> findQueue(@Param("statuses") Collection<TicketStatus> statuses,
      @Param("escalatedOnly") boolean escalatedOnly, Pageable pageable);
}
