package com.cleango.order.dto;

import java.math.BigDecimal;

/**
 * The other side of an order. The phone is masked until the order is accepted, as the
 * personal data law requires.
 */
public record OrderParty(Long id, String name, String phone, BigDecimal rating, int ratingCount) {
}
