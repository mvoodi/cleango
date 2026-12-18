package com.cleango.support.dto;

import java.util.List;

/** A ticket with its participants and messages. */
public record TicketView(
    TicketSummary summary,
    List<Participant> participants,
    String escalationNote,
    List<TicketMessageView> messages) {

  /** A person connected to the conversation. */
  public record Participant(Long id, String name) {
  }
}
