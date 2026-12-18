package com.cleango.support.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A chat message of a ticket. Internal notes are visible to support staff only. */
@Getter
@Entity
@Table(name = "ticket_messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TicketMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "ticket_id")
  private SupportTicket ticket;

  /** Empty for messages written by the system. */
  @Column(name = "author_id")
  private Long authorId;

  @Column(nullable = false)
  private String text;

  @Column(nullable = false)
  private boolean internal;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  TicketMessage(SupportTicket ticket, Long authorId, String text, boolean internal,
      Instant createdAt) {
    this.ticket = ticket;
    this.authorId = authorId;
    this.text = text;
    this.internal = internal;
    this.createdAt = createdAt;
  }
}
