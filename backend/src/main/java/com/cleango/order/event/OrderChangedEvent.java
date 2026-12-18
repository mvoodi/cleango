package com.cleango.order.event;

import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;

/**
 * Something happened to an order. The order module only publishes this event; the notification
 * module decides whom to tell and how (WebSocket, e-mail).
 */
public record OrderChangedEvent(
    Kind kind,
    long orderId,
    String number,
    OrderStatus fromStatus,
    OrderStatus toStatus,
    long clientId,
    Long cleanerId,
    Long previousCleanerId,
    Long companyId,
    PerformerChoice targetType,
    Long targetCleanerId,
    Long targetCompanyId,
    Long actorId,
    String reason) {

  /** What kind of change it was. */
  public enum Kind {
    CREATED,
    STATUS_CHANGED,
    REASSIGNED,
    OFFER_DECLINED
  }
}
