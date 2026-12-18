package com.cleango.order.service;

import com.cleango.cleaner.dto.CleanerWorkInfo;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderRepository;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;
import com.cleango.order.dto.CleanerStats;
import com.cleango.order.dto.FeedItem;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Work of a cleaner with orders: feed, offers, accepting, refusing and status changes. */
@Service
public class CleanerOrderService {

  private static final EnumSet<OrderStatus> FINISHED =
      EnumSet.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED);

  private final OrderRepository orders;
  private final CleanerService cleanerService;
  private final OrderViewAssembler assembler;
  private final ApplicationEventPublisher events;
  private final OrderProperties properties;
  private final Clock clock;

  public CleanerOrderService(OrderRepository orders, CleanerService cleanerService,
      OrderViewAssembler assembler, ApplicationEventPublisher events,
      OrderProperties properties, Clock clock) {
    this.orders = orders;
    this.cleanerService = cleanerService;
    this.assembler = assembler;
    this.events = events;
    this.properties = properties;
    this.clock = clock;
  }

  /** Filters of the order feed; every field is optional. */
  public record FeedFilter(String district, Long serviceTypeId, Instant from, Instant to,
      BigDecimal minPrice) {
  }

  /** Returns the open feed for an independent cleaner, nearest orders first. */
  @Transactional(readOnly = true)
  public List<FeedItem> feed(long cleanerId, FeedFilter filter) {
    requireIndependent(cleanerId);
    String district = filter.district() == null || filter.district().isBlank()
        ? null : filter.district();
    return assembler.toFeedItems(orders.findFeed(clock.instant(), cleanerId, district,
        filter.serviceTypeId(), filter.from(), filter.to(), filter.minPrice()));
  }

  /** Returns orders a client addressed to this cleaner personally. */
  @Transactional(readOnly = true)
  public List<FeedItem> offers(long cleanerId) {
    return assembler.toFeedItems(
        orders.findByStatusAndTargetTypeAndTargetCleanerIdOrderByScheduledAtAsc(
            OrderStatus.CREATED, PerformerChoice.CLEANER, cleanerId));
  }

  /** Returns the cleaner's unfinished orders, nearest first. */
  @Transactional(readOnly = true)
  public List<OrderSummary> activeOrders(long cleanerId) {
    return assembler.toSummaries(orders.findByCleanerIdAndStatusInOrderByScheduledAtAsc(
        cleanerId, OrderStatus.BUSY));
  }

  /** Returns the cleaner's finished orders, newest first. */
  @Transactional(readOnly = true)
  public PageResponse<OrderSummary> history(long cleanerId, int page, int size) {
    Page<Order> result = orders.findByCleanerIdAndStatusInOrderByScheduledAtDesc(
        cleanerId, FINISHED, PageRequest.of(page, size));
    return new PageResponse<>(assembler.toSummaries(result.getContent()), result.getNumber(),
        result.getSize(), result.getTotalElements(), result.getTotalPages());
  }

  /**
   * Accepts an order from the feed or a personal offer. Conditions: the cleaner is online,
   * verified and free at that time. If another cleaner was faster, the cleaner is told so.
   */
  @Transactional
  public OrderView accept(AuthenticatedUser cleaner, long orderId) {
    CleanerWorkInfo work = requireIndependent(cleaner.id());
    if (!work.online()) {
      throw ApiException.conflict("order.cleanerOffline");
    }
    Order order = find(orderId);
    boolean offeredToMe = order.getTargetType() == PerformerChoice.CLEANER
        && Objects.equals(order.getTargetCleanerId(), cleaner.id());
    if (order.getStatus() != OrderStatus.CREATED || !(order.isInOpenFeed() || offeredToMe)) {
      throw ApiException.conflict("order.alreadyTaken");
    }
    if (order.getClientId().equals(cleaner.id())) {
      throw ApiException.conflict("order.ownOrder");
    }
    requireFree(cleaner.id(), order);
    order.accept(cleaner.id(), null, cleaner.id(), clock.instant());
    OrderLocking.flushOrReportTaken(orders, order);
    events.publishEvent(OrderEventFactory.statusChanged(
        order, OrderStatus.CREATED, null, cleaner.id(), null));
    return assembler.toView(order, cleaner);
  }

  /** Declines a personal offer; the order moves to the open feed. */
  @Transactional
  public void declineOffer(AuthenticatedUser cleaner, long orderId) {
    Order order = find(orderId);
    if (!Objects.equals(order.getTargetCleanerId(), cleaner.id())) {
      throw ApiException.forbidden("error.forbidden");
    }
    order.declineOffer();
    events.publishEvent(OrderEventFactory.offerDeclined(order, cleaner.id()));
  }

  /**
   * Refuses an accepted order. Allowed only before leaving for the address; it lowers the
   * cleaner's reliability, and the order goes back to the feed or to the company.
   */
  @Transactional
  public OrderView refuse(AuthenticatedUser cleaner, long orderId, String reason) {
    Order order = findAssigned(orderId, cleaner.id());
    order.release(cleaner.id(), reason, clock.instant());
    cleanerService.registerDecline(cleaner.id());
    events.publishEvent(OrderEventFactory.statusChanged(
        order, OrderStatus.ACCEPTED, cleaner.id(), cleaner.id(), reason));
    return assembler.toView(order, cleaner);
  }

  /** Moves the order one step forward: on the way, cleaning, completed. */
  @Transactional
  public OrderView advance(AuthenticatedUser cleaner, long orderId, OrderStatus target) {
    Order order = findAssigned(orderId, cleaner.id());
    OrderStatus from = order.getStatus();
    Instant now = clock.instant();
    switch (target) {
      case EN_ROUTE -> order.startTrip(cleaner.id(), properties.departureWindow(), now);
      case IN_PROGRESS -> order.startCleaning(cleaner.id(), now);
      case COMPLETED -> {
        order.complete(cleaner.id(), now);
        cleanerService.registerCompletedOrder(cleaner.id());
      }
      default -> throw ApiException.conflict("order.illegalTransition", from, target);
    }
    events.publishEvent(
        OrderEventFactory.statusChanged(order, from, cleaner.id(), cleaner.id(), null));
    return assembler.toView(order, cleaner);
  }

  /** Completed orders and earnings of the cleaner for the period. */
  @Transactional(readOnly = true)
  public CleanerStats stats(long cleanerId, Instant from, Instant to) {
    return new CleanerStats(from, to, orders.countCompleted(cleanerId, from, to),
        orders.sumEarnings(cleanerId, from, to));
  }

  private CleanerWorkInfo requireIndependent(long cleanerId) {
    return cleanerService.findWorkInfo(cleanerId)
        .filter(CleanerWorkInfo::mayTakeFeedOrders)
        .orElseThrow(() -> ApiException.forbidden("order.feedOnlyForIndependent"));
  }

  private void requireFree(long cleanerId, Order order) {
    if (orders.isCleanerBusy(cleanerId, order.getScheduledAt(), order.getEndsAt(),
        order.getId(), OrderStatus.BUSY)) {
      throw ApiException.conflict("order.cleanerBusy");
    }
  }

  private Order findAssigned(long orderId, long cleanerId) {
    Order order = find(orderId);
    if (!order.isAssignedTo(cleanerId)) {
      throw ApiException.forbidden("error.forbidden");
    }
    return order;
  }

  private Order find(long orderId) {
    return orders.findById(orderId).orElseThrow(() -> ApiException.notFound("order.notFound"));
  }
}
