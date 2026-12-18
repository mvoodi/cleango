package com.cleango.order.service;

import com.cleango.common.audit.AuditAction;
import com.cleango.common.audit.AuditService;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.order.domain.CancelledBy;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderRepository;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.dto.OrderView;
import java.time.Clock;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Order tools of the support service: search by number and forced cancellation. */
@Service
public class SupportOrderService {

  private static final String TARGET = "ORDER";

  private final OrderRepository orders;
  private final OrderViewAssembler assembler;
  private final AuditService audit;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public SupportOrderService(OrderRepository orders, OrderViewAssembler assembler,
      AuditService audit, ApplicationEventPublisher events, Clock clock) {
    this.orders = orders;
    this.assembler = assembler;
    this.audit = audit;
    this.events = events;
    this.clock = clock;
  }

  /** Finds an order by its number with all details, in one action. */
  @Transactional(readOnly = true)
  public OrderView findByNumber(String number, AuthenticatedUser operator) {
    String normalized = number.trim().toUpperCase(Locale.ROOT);
    String withPrefix = normalized.startsWith("CG-") ? normalized : "CG-" + normalized;
    Order order = orders.findByNumber(withPrefix)
        .orElseThrow(() -> ApiException.notFound("order.notFound"));
    return assembler.toView(order, operator);
  }

  /** Cancels an order in any active status; the reason is mandatory and goes to the journal. */
  @Transactional
  public OrderView forceCancel(AuthenticatedUser operator, long orderId, String reason) {
    Order order = orders.findById(orderId)
        .orElseThrow(() -> ApiException.notFound("order.notFound"));
    OrderStatus from = order.getStatus();
    Long cleanerId = order.getCleanerId();
    order.cancel(CancelledBy.SUPPORT, operator.id(), reason.trim(), clock.instant());
    audit.record(operator.id(), AuditAction.ORDER_FORCE_CANCELLED, TARGET, orderId,
        order.getNumber() + ": " + reason);
    events.publishEvent(OrderEventFactory.statusChanged(order, from, cleanerId, operator.id(),
        order.getCancelReason()));
    return assembler.toView(order, operator);
  }
}
