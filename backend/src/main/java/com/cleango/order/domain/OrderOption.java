package com.cleango.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** An option as it was priced at the moment of ordering; later catalog changes do not touch it. */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderOption {

  @Column(name = "option_id", nullable = false)
  private Long optionId;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private BigDecimal price;

  public OrderOption(Long optionId, String name, BigDecimal price) {
    this.optionId = optionId;
    this.name = name;
    this.price = price;
  }
}
