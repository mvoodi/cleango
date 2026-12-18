package com.cleango.order.dto;

import com.cleango.order.domain.PerformerChoice;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Set;

/** The order form: service, options, area, address, time, comment and the performer choice. */
public record CreateOrderRequest(
    @NotNull Long serviceTypeId,
    Set<Long> optionIds,
    @Min(1) @Max(1000) int areaSquareMeters,
    @NotBlank @Size(max = 100) String district,
    @NotBlank @Size(max = 255) String street,
    @Size(max = 50) String apartment,
    @NotNull @Future Instant scheduledAt,
    @Size(max = 1000) String comment,
    @NotNull PerformerChoice performerChoice,
    Long cleanerId,
    Long companyId) {

  public Set<Long> optionIds() {
    return optionIds == null ? Set.of() : optionIds;
  }
}
