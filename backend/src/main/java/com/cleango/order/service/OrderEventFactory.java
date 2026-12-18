package com.cleango.order.service;

import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.event.OrderChangedEvent;
import com.cleango.order.event.OrderChangedEvent.Kind;

/** Builds {@link OrderChangedEvent} instances from the current state of an order. */
final class OrderEventFactory {

  private OrderEventFactory() {
  }

  static OrderChangedEvent created(Order order) {
    return build(Kind.CREATED, order, null, null, order.getClientId(), null);
  }

  static OrderChangedEvent statusChanged(Order order, OrderStatus from, Long previousCleanerId,
      Long actorId, String reason) {
    return build(Kind.STATUS_CHANGED, order, from, previousCleanerId, actorId, reason);
  }

  static OrderChangedEvent reassigned(Order order, Long previousCleanerId, long actorId) {
    return build(Kind.REASSIGNED, order, order.getStatus(), previousCleanerId, actorId, null);
  }

  static OrderChangedEvent offerDeclined(Order order, long cleanerId) {
    return build(Kind.OFFER_DECLINED, order, order.getStatus(), cleanerId, cleanerId, null);
  }

  private static OrderChangedEvent build(Kind kind, Order order, OrderStatus from,
      Long previousCleanerId, Long actorId, String reason) {
    return new OrderChangedEvent(kind, order.getId(), order.getNumber(), from, order.getStatus(),
        order.getClientId(), order.getCleanerId(), previousCleanerId, order.getCompanyId(),
        order.getTargetType(), order.getTargetCleanerId(), order.getTargetCompanyId(), actorId,
        reason);
  }
}
