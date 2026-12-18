package com.cleango.order.domain;

/** Who cancelled an order. */
public enum CancelledBy {
  CLIENT,
  SUPPORT,
  /** Nobody accepted the order in time. */
  SYSTEM
}
