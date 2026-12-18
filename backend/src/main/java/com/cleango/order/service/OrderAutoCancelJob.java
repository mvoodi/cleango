package com.cleango.order.service;

import com.cleango.order.domain.CancelledBy;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderRepository;
import com.cleango.order.domain.OrderStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cancels orders nobody accepted by 30 minutes before the cleaning time, so the client learns
 * about it in time instead of waiting for nobody.
 */
@Slf4j
@Component
public class OrderAutoCancelJob {

  private final OrderRepository orders;
  private final ApplicationEventPublisher events;
  private final OrderProperties properties;
  private final MessageSource messages;
  private final Clock clock;

  public OrderAutoCancelJob(OrderRepository orders, ApplicationEventPublisher events,
      OrderProperties properties, MessageSource messages, Clock clock) {
    this.orders = orders;
    this.events = events;
    this.properties = properties;
    this.messages = messages;
    this.clock = clock;
  }

  /** Runs every minute. */
  @Scheduled(fixedDelayString = "PT1M")
  @Transactional
  public void cancelUnclaimedOrders() {
    Instant now = clock.instant();
    List<Order> unclaimed = orders.findByStatusAndScheduledAtLessThanEqual(
        OrderStatus.CREATED, now.plus(properties.autoCancelBefore()));
    String reason = messages.getMessage("order.autoCancelReason", null,
        LocaleContextHolder.getLocale());
    for (Order order : unclaimed) {
      order.cancel(CancelledBy.SYSTEM, null, reason, now);
      events.publishEvent(
          OrderEventFactory.statusChanged(order, OrderStatus.CREATED, null, null, reason));
    }
    if (!unclaimed.isEmpty()) {
      log.info("Cancelled {} unclaimed orders", unclaimed.size());
    }
  }
}
