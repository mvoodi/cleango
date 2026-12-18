package com.cleango.order.dto;

import java.math.BigDecimal;

/** An option included in an order. */
public record OrderOptionView(Long id, String name, BigDecimal price) {
}
