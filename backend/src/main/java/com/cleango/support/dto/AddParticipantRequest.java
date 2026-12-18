package com.cleango.support.dto;

import jakarta.validation.constraints.NotNull;

/** Connects the client or the cleaner of the ticket's order to the conversation. */
public record AddParticipantRequest(@NotNull OrderSide side) {

  /** Which side of the order to connect. */
  public enum OrderSide { CLIENT, CLEANER }
}
