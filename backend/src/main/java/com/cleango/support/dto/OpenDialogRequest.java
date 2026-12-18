package com.cleango.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Support opens a separate conversation with one side of an order. */
public record OpenDialogRequest(
    @NotNull Long orderId,
    @NotNull AddParticipantRequest.OrderSide side,
    @NotBlank @Size(max = 200) String subject,
    @NotBlank @Size(max = 4000) String text) {
}
