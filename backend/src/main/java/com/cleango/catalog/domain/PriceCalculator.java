package com.cleango.catalog.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * Price rule of the platform: base price for the included area, a rate for every extra square
 * meter and the sum of chosen options. Pure domain logic without dependencies.
 */
public final class PriceCalculator {

  private static final int MONEY_SCALE = 2;

  private PriceCalculator() {
  }

  /** The parts of a price, so the client sees where the total comes from. */
  public record Quote(BigDecimal basePrice, BigDecimal extraAreaPrice, BigDecimal optionsPrice,
      BigDecimal total, int durationMinutes) {
  }

  /** Calculates the price of a service of the given area with the chosen options. */
  public static Quote calculate(ServiceType service, int areaSquareMeters,
      Collection<ServiceOption> options) {
    int extraArea = Math.max(0, areaSquareMeters - service.getIncludedArea());
    BigDecimal extraAreaPrice = service.getPricePerSquareMeter()
        .multiply(BigDecimal.valueOf(extraArea));
    BigDecimal optionsPrice = options.stream()
        .map(ServiceOption::getPrice)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    int optionMinutes = options.stream().mapToInt(ServiceOption::getExtraMinutes).sum();
    BigDecimal total = service.getBasePrice().add(extraAreaPrice).add(optionsPrice);
    return new Quote(money(service.getBasePrice()), money(extraAreaPrice), money(optionsPrice),
        money(total), service.getDurationMinutes() + optionMinutes);
  }

  private static BigDecimal money(BigDecimal value) {
    return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
  }
}
