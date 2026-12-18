package com.cleango.catalog.dto;

import java.math.BigDecimal;
import java.util.List;

/** Calculated price with its parts and the chosen options. */
public record QuoteResponse(
    Long serviceTypeId,
    String serviceName,
    int areaSquareMeters,
    List<ChosenOption> options,
    BigDecimal basePrice,
    BigDecimal extraAreaPrice,
    BigDecimal optionsPrice,
    BigDecimal total,
    int durationMinutes) {

  /** An option included in the price. */
  public record ChosenOption(Long id, String name, BigDecimal price) {
  }
}
