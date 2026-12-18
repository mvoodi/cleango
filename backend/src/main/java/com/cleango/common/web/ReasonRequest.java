package com.cleango.common.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A decision that must be explained, such as a rejection or a cancellation. */
public record ReasonRequest(@NotBlank @Size(max = 500) String reason) {
}
