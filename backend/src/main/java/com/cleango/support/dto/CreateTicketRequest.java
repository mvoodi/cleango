package com.cleango.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A new ticket: general or about one of the user's orders. */
public record CreateTicketRequest(
    @NotBlank @Size(max = 200) String subject,
    Long orderId,
    @NotBlank @Size(max = 4000) String text) {
}
