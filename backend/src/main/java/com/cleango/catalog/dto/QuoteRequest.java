package com.cleango.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

/** What the client is choosing on the order form. */
public record QuoteRequest(
    @NotNull Long serviceTypeId,
    @Min(1) @Max(1000) int areaSquareMeters,
    Set<Long> optionIds) {

  public Set<Long> optionIds() {
    return optionIds == null ? Set.of() : optionIds;
  }
}
