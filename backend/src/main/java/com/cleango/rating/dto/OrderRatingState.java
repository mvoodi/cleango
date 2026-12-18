package com.cleango.rating.dto;

import java.time.Instant;

/** Rating state of an order for the viewer: may they still rate, and what was given. */
public record OrderRatingState(
    boolean canRate, Instant deadline, Integer myScore, String myComment, Integer receivedScore) {
}
