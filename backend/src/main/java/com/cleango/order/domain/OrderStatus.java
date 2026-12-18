package com.cleango.order.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Status model of an order (section 4.2.8 of the specification). Allowed transitions are
 * declared here once; nothing else in the system decides whether a transition is possible.
 */
public enum OrderStatus {
  CREATED,
  ACCEPTED,
  EN_ROUTE,
  IN_PROGRESS,
  COMPLETED,
  CANCELLED;

  private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
      CREATED, EnumSet.of(ACCEPTED, CANCELLED),
      ACCEPTED, EnumSet.of(CREATED, EN_ROUTE, CANCELLED),
      EN_ROUTE, EnumSet.of(IN_PROGRESS, CANCELLED),
      IN_PROGRESS, EnumSet.of(COMPLETED, CANCELLED),
      COMPLETED, EnumSet.noneOf(OrderStatus.class),
      CANCELLED, EnumSet.noneOf(OrderStatus.class));

  /** Statuses in which a cleaner is busy with the order. */
  public static final Set<OrderStatus> BUSY = EnumSet.of(ACCEPTED, EN_ROUTE, IN_PROGRESS);

  /** Statuses of orders that are not finished yet. */
  public static final Set<OrderStatus> ACTIVE = EnumSet.of(CREATED, ACCEPTED, EN_ROUTE,
      IN_PROGRESS);

  /** Whether the order may move from this status to the target one. */
  public boolean canTransitionTo(OrderStatus target) {
    return TRANSITIONS.get(this).contains(target);
  }

  /** A client may cancel only before the cleaner has left for the address. */
  public boolean isCancellableByClient() {
    return this == CREATED || this == ACCEPTED;
  }

  public boolean isActive() {
    return ACTIVE.contains(this);
  }
}
