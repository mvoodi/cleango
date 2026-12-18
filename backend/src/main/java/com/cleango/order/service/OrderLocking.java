package com.cleango.order.service;

import com.cleango.common.error.ApiException;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

/** Writes an order immediately so that a lost race shows up inside the business method. */
final class OrderLocking {

  private OrderLocking() {
  }

  /**
   * Flushes the order. If another user changed it meanwhile (for example a second cleaner
   * accepted it a moment earlier), the version check fails and the user gets a clear message.
   */
  static void flushOrReportTaken(OrderRepository orders, Order order) {
    try {
      orders.saveAndFlush(order);
    } catch (ObjectOptimisticLockingFailureException exception) {
      throw ApiException.conflict("order.alreadyTaken");
    }
  }
}
