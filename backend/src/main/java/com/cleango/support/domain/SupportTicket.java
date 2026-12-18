package com.cleango.support.domain;

import com.cleango.common.domain.BaseEntity;
import com.cleango.common.error.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A support ticket: a chat between users and support. Status follows the conversation: an
 * operator's reply waits for the user, the user's reply brings the ticket back to work.
 */
@Getter
@Entity
@Table(name = "support_tickets")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SupportTicket extends BaseEntity {

  @Column(name = "author_id", nullable = false)
  private Long authorId;

  @Column(name = "order_id")
  private Long orderId;

  @Column(nullable = false)
  private String subject;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TicketStatus status;

  @Column(name = "assignee_id")
  private Long assigneeId;

  @Column(nullable = false)
  private boolean escalated;

  @Column(name = "escalation_note")
  private String escalationNote;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "ticket_participants", joinColumns = @JoinColumn(name = "ticket_id"))
  @Column(name = "user_id")
  private Set<Long> participantIds = new HashSet<>();

  @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
  @OrderBy("createdAt asc, id asc")
  private List<TicketMessage> messages = new ArrayList<>();

  /** A user opens a ticket, generally or about one order. */
  public static SupportTicket open(long authorId, Long orderId, String subject, String text,
      Instant now) {
    SupportTicket ticket = new SupportTicket();
    ticket.authorId = authorId;
    ticket.orderId = orderId;
    ticket.subject = subject;
    ticket.status = TicketStatus.NEW;
    ticket.participantIds.add(authorId);
    ticket.messages.add(new TicketMessage(ticket, authorId, text, false, now));
    ticket.updatedAt = now;
    return ticket;
  }

  /**
   * Support opens a separate dialog with a user. The first message comes from support, so the
   * ticket waits for the user.
   */
  public static SupportTicket openBySupport(long userId, Long orderId, String subject,
      long operatorId, String text, Instant now) {
    SupportTicket ticket = new SupportTicket();
    ticket.authorId = userId;
    ticket.orderId = orderId;
    ticket.subject = subject;
    ticket.assigneeId = operatorId;
    ticket.status = TicketStatus.WAITING_USER;
    ticket.participantIds.add(userId);
    ticket.messages.add(new TicketMessage(ticket, operatorId, text, false, now));
    ticket.updatedAt = now;
    return ticket;
  }

  /**
   * The system opens a task for support about a user, for example a blocked one with active
   * orders. The note is internal and nobody is connected yet: the operator decides whom to
   * involve.
   */
  public static SupportTicket openBySystem(long aboutUserId, Long orderId, String subject,
      String note, Instant now) {
    SupportTicket ticket = new SupportTicket();
    ticket.authorId = aboutUserId;
    ticket.orderId = orderId;
    ticket.subject = subject;
    ticket.status = TicketStatus.NEW;
    ticket.messages.add(new TicketMessage(ticket, null, note, true, now));
    ticket.updatedAt = now;
    return ticket;
  }

  /** A user writes into the ticket; a closed or waiting ticket comes back to work. */
  public void addUserMessage(long userId, String text, Instant now) {
    messages.add(new TicketMessage(this, userId, text, false, now));
    if (status == TicketStatus.WAITING_USER || status == TicketStatus.CLOSED) {
      status = assigneeId == null ? TicketStatus.NEW : TicketStatus.IN_PROGRESS;
    }
    updatedAt = now;
  }

  /** An operator replies or leaves an internal note. A reply waits for the user. */
  public void addOperatorMessage(long operatorId, String text, boolean internal, Instant now) {
    messages.add(new TicketMessage(this, operatorId, text, internal, now));
    if (assigneeId == null) {
      assigneeId = operatorId;
    }
    if (!internal) {
      status = TicketStatus.WAITING_USER;
    } else if (status == TicketStatus.NEW) {
      status = TicketStatus.IN_PROGRESS;
    }
    updatedAt = now;
  }

  /** An operator takes the ticket into work. */
  public void take(long operatorId, Instant now) {
    if (status == TicketStatus.CLOSED) {
      throw ApiException.conflict("support.ticketClosed");
    }
    assigneeId = operatorId;
    status = TicketStatus.IN_PROGRESS;
    updatedAt = now;
  }

  public void changeStatus(TicketStatus newStatus, Instant now) {
    status = newStatus;
    updatedAt = now;
  }

  /** Connects another person, for example the cleaner of the order, to the conversation. */
  public void addParticipant(long userId, Instant now) {
    participantIds.add(userId);
    updatedAt = now;
  }

  /** Hands the ticket over to the main administrator, who decides on a block. */
  public void escalate(String note, Instant now) {
    escalated = true;
    escalationNote = note;
    updatedAt = now;
  }

  public boolean isVisibleTo(long userId) {
    return participantIds.contains(userId);
  }
}
