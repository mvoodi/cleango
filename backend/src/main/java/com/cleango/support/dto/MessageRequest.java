package com.cleango.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A message of a user in a ticket. */
public record MessageRequest(@NotBlank @Size(max = 4000) String text) {
}
