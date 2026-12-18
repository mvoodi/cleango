package com.cleango.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceCalculatorTest {

  private final ServiceType service = new ServiceType(new ServiceType.Details(
      "Генеральная уборка", "Описание", "Пыль", new BigDecimal("3000"), 40,
      new BigDecimal("50"), 240, 1));

  @Test
  void areaWithinIncludedCostsTheBasePrice() {
    PriceCalculator.Quote quote = PriceCalculator.calculate(service, 35, List.of());

    assertThat(quote.total()).isEqualByComparingTo("3000.00");
    assertThat(quote.extraAreaPrice()).isEqualByComparingTo("0");
    assertThat(quote.durationMinutes()).isEqualTo(240);
  }

  @Test
  void extraAreaAndOptionsAreAdded() {
    ServiceOption fridge = new ServiceOption(service, "Холодильник", new BigDecimal("500"), 30);
    ServiceOption oven = new ServiceOption(service, "Духовка", new BigDecimal("600"), 40);

    PriceCalculator.Quote quote = PriceCalculator.calculate(service, 60, List.of(fridge, oven));

    assertThat(quote.extraAreaPrice()).isEqualByComparingTo("1000.00");
    assertThat(quote.optionsPrice()).isEqualByComparingTo("1100.00");
    assertThat(quote.total()).isEqualByComparingTo("5100.00");
    assertThat(quote.durationMinutes()).isEqualTo(310);
    assertThat(quote.total().scale()).isEqualTo(2);
  }
}
