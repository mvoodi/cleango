package com.cleango.support.service;

import com.cleango.order.service.OrderService;
import com.cleango.support.domain.SupportTicket;
import com.cleango.support.domain.TicketMessage;
import com.cleango.support.dto.TicketMessageView;
import com.cleango.support.dto.TicketSummary;
import com.cleango.support.dto.TicketView;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Builds ticket DTOs with the names of people and the order number. */
@Component
public class TicketViewAssembler {

  private final UserService userService;
  private final OrderService orderService;

  public TicketViewAssembler(UserService userService, OrderService orderService) {
    this.userService = userService;
    this.orderService = orderService;
  }

  /** Builds list rows. */
  public List<TicketSummary> toSummaries(List<SupportTicket> tickets) {
    Set<Long> ids = new HashSet<>();
    tickets.forEach(ticket -> {
      ids.add(ticket.getAuthorId());
      if (ticket.getAssigneeId() != null) {
        ids.add(ticket.getAssigneeId());
      }
    });
    Map<Long, UserSummary> people = userService.getSummaries(ids);
    return tickets.stream().map(ticket -> toSummary(ticket, people)).toList();
  }

  /**
   * Builds the full ticket.
   *
   * @param includeInternal whether internal notes are shown (support staff only)
   */
  public TicketView toView(SupportTicket ticket, boolean includeInternal) {
    Set<Long> ids = new HashSet<>(ticket.getParticipantIds());
    ids.add(ticket.getAuthorId());
    if (ticket.getAssigneeId() != null) {
      ids.add(ticket.getAssigneeId());
    }
    ticket.getMessages().stream().map(TicketMessage::getAuthorId)
        .filter(Objects::nonNull).forEach(ids::add);
    Map<Long, UserSummary> people = userService.getSummaries(ids);
    List<TicketView.Participant> participants = ticket.getParticipantIds().stream()
        .map(id -> new TicketView.Participant(id, nameOf(people, id)))
        .toList();
    List<TicketMessageView> messages = ticket.getMessages().stream()
        .filter(message -> includeInternal || !message.isInternal())
        .map(message -> new TicketMessageView(message.getId(), message.getAuthorId(),
            message.getAuthorId() == null ? null : nameOf(people, message.getAuthorId()),
            isFromSupport(ticket, message), message.getText(), message.isInternal(),
            message.getCreatedAt()))
        .toList();
    return new TicketView(toSummary(ticket, people), participants,
        includeInternal ? ticket.getEscalationNote() : null, messages);
  }

  private TicketSummary toSummary(SupportTicket ticket, Map<Long, UserSummary> people) {
    String orderNumber = ticket.getOrderId() == null ? null
        : orderService.getParticipants(ticket.getOrderId()).number();
    return new TicketSummary(ticket.getId(), ticket.getSubject(), ticket.getStatus(),
        ticket.getOrderId(), orderNumber, ticket.getAuthorId(),
        nameOf(people, ticket.getAuthorId()), ticket.getAssigneeId(),
        ticket.getAssigneeId() == null ? null : nameOf(people, ticket.getAssigneeId()),
        ticket.isEscalated(), ticket.getCreatedAt(), ticket.getUpdatedAt());
  }

  /** Support staff are never participants, so any other author is support or the system. */
  private static boolean isFromSupport(SupportTicket ticket, TicketMessage message) {
    return message.getAuthorId() == null
        || !ticket.getParticipantIds().contains(message.getAuthorId());
  }

  private static String nameOf(Map<Long, UserSummary> people, Long id) {
    UserSummary person = people.get(id);
    return person == null ? null : person.fullName();
  }
}
