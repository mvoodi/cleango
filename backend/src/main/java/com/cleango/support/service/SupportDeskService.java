package com.cleango.support.service;

import com.cleango.common.audit.AuditAction;
import com.cleango.common.audit.AuditService;
import com.cleango.common.error.ApiException;
import com.cleango.common.web.PageResponse;
import com.cleango.order.dto.OrderParticipants;
import com.cleango.order.service.OrderService;
import com.cleango.support.domain.SupportTicket;
import com.cleango.support.domain.SupportTicketRepository;
import com.cleango.support.domain.TicketStatus;
import com.cleango.support.dto.AddParticipantRequest.OrderSide;
import com.cleango.support.dto.OpenDialogRequest;
import com.cleango.support.dto.TicketSummary;
import com.cleango.support.dto.TicketView;
import com.cleango.support.event.TicketMessagePostedEvent;
import java.time.Clock;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The operator's desk: ticket queue, replies, internal notes, participants and escalation. */
@Service
public class SupportDeskService {

  private static final String TARGET = "TICKET";

  private final SupportTicketRepository tickets;
  private final OrderService orderService;
  private final TicketViewAssembler assembler;
  private final AuditService audit;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public SupportDeskService(SupportTicketRepository tickets, OrderService orderService,
      TicketViewAssembler assembler, AuditService audit, ApplicationEventPublisher events,
      Clock clock) {
    this.tickets = tickets;
    this.orderService = orderService;
    this.assembler = assembler;
    this.audit = audit;
    this.events = events;
    this.clock = clock;
  }

  /** Lists tickets in the given statuses; optionally only those handed to the admin. */
  @Transactional(readOnly = true)
  public PageResponse<TicketSummary> queue(Collection<TicketStatus> statuses,
      boolean escalatedOnly, int page, int size) {
    Collection<TicketStatus> filter = statuses == null || statuses.isEmpty()
        ? EnumSet.allOf(TicketStatus.class) : statuses;
    Page<SupportTicket> result = tickets.findQueue(filter, escalatedOnly,
        PageRequest.of(page, size));
    return new PageResponse<>(assembler.toSummaries(result.getContent()), result.getNumber(),
        result.getSize(), result.getTotalElements(), result.getTotalPages());
  }

  /** Opens a ticket with internal notes. */
  @Transactional(readOnly = true)
  public TicketView get(long ticketId) {
    return assembler.toView(find(ticketId), true);
  }

  /** Takes a ticket into work. */
  @Transactional
  public TicketView take(long operatorId, long ticketId) {
    SupportTicket ticket = find(ticketId);
    ticket.take(operatorId, clock.instant());
    return assembler.toView(ticket, true);
  }

  /** Replies to the user or adds an internal note. */
  @Transactional
  public TicketView postMessage(long operatorId, long ticketId, String text, boolean internal) {
    SupportTicket ticket = find(ticketId);
    ticket.addOperatorMessage(operatorId, text.trim(), internal, clock.instant());
    if (!internal) {
      publishToParticipants(ticket, operatorId);
    }
    return assembler.toView(ticket, true);
  }

  /** Connects the client or the cleaner of the ticket's order to the conversation. */
  @Transactional
  public TicketView addParticipant(long operatorId, long ticketId, OrderSide side) {
    SupportTicket ticket = find(ticketId);
    if (ticket.getOrderId() == null) {
      throw ApiException.conflict("support.noOrder");
    }
    long userId = sideOf(orderService.getParticipants(ticket.getOrderId()), side);
    ticket.addParticipant(userId, clock.instant());
    if (ticket.getAssigneeId() == null) {
      ticket.take(operatorId, clock.instant());
    }
    return assembler.toView(ticket, true);
  }

  /** Opens a separate conversation with one side of an order. */
  @Transactional
  public TicketView openDialog(long operatorId, OpenDialogRequest request) {
    long userId = sideOf(orderService.getParticipants(request.orderId()), request.side());
    SupportTicket ticket = tickets.save(SupportTicket.openBySupport(userId, request.orderId(),
        request.subject().trim(), operatorId, request.text().trim(), clock.instant()));
    publishToParticipants(ticket, operatorId);
    return assembler.toView(ticket, true);
  }

  /** Changes the status manually, for example closes a solved ticket. */
  @Transactional
  public TicketView changeStatus(long ticketId, TicketStatus status) {
    SupportTicket ticket = find(ticketId);
    ticket.changeStatus(status, clock.instant());
    return assembler.toView(ticket, true);
  }

  /** Hands a violation over to the main administrator for a decision on blocking. */
  @Transactional
  public TicketView escalate(long operatorId, long ticketId, String note) {
    SupportTicket ticket = find(ticketId);
    ticket.escalate(note.trim(), clock.instant());
    audit.record(operatorId, AuditAction.TICKET_ESCALATED, TARGET, ticketId, note);
    return assembler.toView(ticket, true);
  }

  /**
   * Opens a ticket on behalf of the system, for example for active orders of a blocked user,
   * so that support takes care of them. The note is internal.
   */
  @Transactional
  public void openSystemTicket(long userId, Long orderId, String subject, String note) {
    tickets.save(SupportTicket.openBySystem(userId, orderId, subject, note, clock.instant()));
  }

  private void publishToParticipants(SupportTicket ticket, long operatorId) {
    events.publishEvent(new TicketMessagePostedEvent(ticket.getId(), ticket.getSubject(),
        operatorId, Set.copyOf(ticket.getParticipantIds())));
  }

  private static long sideOf(OrderParticipants order, OrderSide side) {
    Long userId = side == OrderSide.CLIENT ? order.clientId() : order.cleanerId();
    if (userId == null) {
      throw ApiException.conflict("support.sideMissing");
    }
    return userId;
  }

  private SupportTicket find(long ticketId) {
    return tickets.findById(ticketId)
        .orElseThrow(() -> ApiException.notFound("support.ticketNotFound"));
  }
}
