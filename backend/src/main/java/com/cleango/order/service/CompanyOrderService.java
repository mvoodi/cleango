package com.cleango.order.service;

import com.cleango.cleaner.dto.CleanerWorkInfo;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.company.service.CompanyService;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderRepository;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.dto.FeedItem;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import com.cleango.order.dto.StaffAvailability;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orders of a company (reduced role of the specification): viewing, assigning a cleaner of the
 * staff, reassigning and removing the assignment before the cleaner leaves.
 */
@Service
public class CompanyOrderService {

  private final OrderRepository orders;
  private final CompanyService companyService;
  private final CleanerService cleanerService;
  private final OrderViewAssembler assembler;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public CompanyOrderService(OrderRepository orders, CompanyService companyService,
      CleanerService cleanerService, OrderViewAssembler assembler,
      ApplicationEventPublisher events, Clock clock) {
    this.orders = orders;
    this.companyService = companyService;
    this.cleanerService = cleanerService;
    this.assembler = assembler;
    this.events = events;
    this.clock = clock;
  }

  /** Lists the company's orders in the given statuses. */
  @Transactional(readOnly = true)
  public List<OrderSummary> list(long adminId, Collection<OrderStatus> statuses) {
    long companyId = companyService.requireOperationalCompanyOf(adminId);
    return assembler.toSummaries(orders.findCompanyOrders(companyId, statuses));
  }

  /** Returns the open feed, from which the company may also take orders. */
  @Transactional(readOnly = true)
  public List<FeedItem> feed(long adminId) {
    companyService.requireOperationalCompanyOf(adminId);
    return assembler.toFeedItems(
        orders.findFeed(clock.instant(), adminId, null, null, null, null, null));
  }

  /** Lists the staff with a mark whether each cleaner is free at the order's time. */
  @Transactional(readOnly = true)
  public List<StaffAvailability> staffForOrder(long adminId, long orderId) {
    long companyId = companyService.requireOperationalCompanyOf(adminId);
    Order order = find(orderId);
    return cleanerService.listStaff(companyId).stream()
        .map(member -> new StaffAvailability(member.userId(), member.fullName(),
            member.online(), member.rating(), member.completedOrders(),
            isBusy(member.userId(), order)))
        .toList();
  }

  /**
   * Assigns a cleaner of the staff. A new order ("Создан") becomes "Принят"; an accepted order
   * gets another cleaner (reassignment) as long as nobody has left for the address.
   */
  @Transactional
  public OrderView assign(AuthenticatedUser admin, long orderId, long cleanerId) {
    long companyId = companyService.requireOperationalCompanyOf(admin.id());
    requireStaff(companyId, cleanerId);
    Order order = find(orderId);
    if (isBusy(cleanerId, order)) {
      throw ApiException.conflict("order.cleanerBusy");
    }
    if (order.getStatus() == OrderStatus.ACCEPTED
        && Objects.equals(order.getCompanyId(), companyId)) {
      Long previous = order.getCleanerId();
      order.reassign(cleanerId, admin.id(), clock.instant());
      OrderLocking.flushOrReportTaken(orders, order);
      events.publishEvent(OrderEventFactory.reassigned(order, previous, admin.id()));
      return assembler.toView(order, admin);
    }
    boolean available = order.getStatus() == OrderStatus.CREATED
        && (order.isInOpenFeed() || Objects.equals(order.getTargetCompanyId(), companyId));
    if (!available) {
      throw ApiException.conflict("order.alreadyTaken");
    }
    order.accept(cleanerId, companyId, admin.id(), clock.instant());
    OrderLocking.flushOrReportTaken(orders, order);
    events.publishEvent(
        OrderEventFactory.statusChanged(order, OrderStatus.CREATED, null, admin.id(), null));
    return assembler.toView(order, admin);
  }

  /** Removes the assignment; the order stays with the company as "Создан". */
  @Transactional
  public OrderView unassign(AuthenticatedUser admin, long orderId) {
    long companyId = companyService.requireOperationalCompanyOf(admin.id());
    Order order = find(orderId);
    if (!Objects.equals(order.getCompanyId(), companyId)) {
      throw ApiException.forbidden("error.forbidden");
    }
    Long previous = order.getCleanerId();
    order.release(admin.id(), null, clock.instant());
    events.publishEvent(OrderEventFactory.statusChanged(
        order, OrderStatus.ACCEPTED, previous, admin.id(), null));
    return assembler.toView(order, admin);
  }

  private void requireStaff(long companyId, long cleanerId) {
    boolean member = cleanerService.findWorkInfo(cleanerId)
        .map(CleanerWorkInfo::companyId)
        .map(id -> id == companyId)
        .orElse(false);
    if (!member) {
      throw ApiException.badRequest("company.staffNotFound");
    }
  }

  private boolean isBusy(long cleanerId, Order order) {
    return orders.isCleanerBusy(cleanerId, order.getScheduledAt(), order.getEndsAt(),
        order.getId(), OrderStatus.BUSY);
  }

  private Order find(long orderId) {
    return orders.findById(orderId).orElseThrow(() -> ApiException.notFound("order.notFound"));
  }
}
