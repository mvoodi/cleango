package com.cleango.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** An operator's reply, or an internal note the user does not see. */
public record OperatorMessageRequest(@NotBlank @Size(max = 4000) String text, boolean internal) {
}
