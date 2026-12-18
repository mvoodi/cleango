package com.cleango.rating.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** A score from 1 to 5 and an optional review. */
public record RateRequest(@Min(1) @Max(5) int score, @Size(max = 1000) String comment) {
}
