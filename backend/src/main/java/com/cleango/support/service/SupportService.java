package com.cleango.support.service;

import com.cleango.common.error.ApiException;
import com.cleango.common.web.PageResponse;
import com.cleango.order.dto.OrderParticipants;
import com.cleango.order.service.OrderService;
import com.cleango.support.domain.SupportTicket;
import com.cleango.support.domain.SupportTicketRepository;
import com.cleango.support.dto.CreateTicketRequest;
import com.cleango.support.dto.TicketSummary;
import com.cleango.support.dto.TicketView;
import com.cleango.support.event.TicketMessagePostedEvent;
import java.time.Clock;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Support tickets as users see them: create, read and answer. */
@Service
public class SupportService {

  private final SupportTicketRepository tickets;
  private final OrderService orderService;
  private final TicketViewAssembler assembler;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public SupportService(SupportTicketRepository tickets, OrderService orderService,
      TicketViewAssembler assembler, ApplicationEventPublisher events, Clock clock) {
    this.tickets = tickets;
    this.orderService = orderService;
    this.assembler = assembler;
    this.events = events;
    this.clock = clock;
  }

  /** Opens a ticket; a ticket about an order is allowed only to that order's participants. */
  @Transactional
  public TicketView create(long userId, CreateTicketRequest request) {
    if (request.orderId() != null) {
      OrderParticipants order = orderService.getParticipants(request.orderId());
      boolean participant = Objects.equals(order.clientId(), userId)
          || Objects.equals(order.cleanerId(), userId);
      if (!participant) {
        throw ApiException.forbidden("error.forbidden");
      }
    }
    SupportTicket ticket = tickets.save(SupportTicket.open(userId, request.orderId(),
        request.subject().trim(), request.text().trim(), clock.instant()));
    return assembler.toView(ticket, false);
  }

  /** Lists the tickets the user takes part in, recently active first. */
  @Transactional(readOnly = true)
  public PageResponse<TicketSummary> listOwn(long userId, int page, int size) {
    Page<SupportTicket> result = tickets.findVisibleTo(userId, PageRequest.of(page, size));
    return new PageResponse<>(assembler.toSummaries(result.getContent()), result.getNumber(),
        result.getSize(), result.getTotalElements(), result.getTotalPages());
  }

  /** Opens a ticket without internal notes. */
  @Transactional(readOnly = true)
  public TicketView get(long userId, long ticketId) {
    return assembler.toView(findVisible(userId, ticketId), false);
  }

  /** Adds the user's message; the operator and other participants are told at once. */
  @Transactional
  public TicketView postMessage(long userId, long ticketId, String text) {
    SupportTicket ticket = findVisible(userId, ticketId);
    ticket.addUserMessage(userId, text.trim(), clock.instant());
    Set<Long> recipients = new HashSet<>(ticket.getParticipantIds());
    if (ticket.getAssigneeId() != null) {
      recipients.add(ticket.getAssigneeId());
    }
    recipients.remove(userId);
    events.publishEvent(new TicketMessagePostedEvent(ticket.getId(), ticket.getSubject(),
        userId, recipients));
    return assembler.toView(ticket, false);
  }

  private SupportTicket findVisible(long userId, long ticketId) {
    SupportTicket ticket = tickets.findById(ticketId)
        .orElseThrow(() -> ApiException.notFound("support.ticketNotFound"));
    if (!ticket.isVisibleTo(userId)) {
      throw ApiException.forbidden("error.forbidden");
    }
    return ticket;
  }
}
