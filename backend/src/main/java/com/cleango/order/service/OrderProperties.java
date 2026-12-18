package com.cleango.order.service;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Time rules of orders from {@code cleango.orders.*}. */
@ConfigurationProperties(prefix = "cleango.orders")
public record OrderProperties(
    Duration minLeadTime,
    Duration maxAdvance,
    Duration autoCancelBefore,
    Duration departureWindow,
    Duration ratingWindow) {
}
