package com.cleango.admin.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** A block with a reason; without {@code until} the block is permanent. */
public record BlockUserRequest(@NotBlank @Size(max = 500) String reason, @Future Instant until) {
}
