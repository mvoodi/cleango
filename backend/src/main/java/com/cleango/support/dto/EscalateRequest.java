package com.cleango.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Why the ticket goes to the main administrator, for example a rule violation. */
public record EscalateRequest(@NotBlank @Size(max = 1000) String note) {
}
