package com.cleango.order.service;

import com.cleango.catalog.dto.QuoteRequest;
import com.cleango.catalog.dto.QuoteResponse;
import com.cleango.catalog.service.CatalogService;
import com.cleango.cleaner.dto.CleanerWorkInfo;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.company.dto.CompanyInfo;
import com.cleango.company.service.CompanyService;
import com.cleango.order.domain.CancelledBy;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderOption;
import com.cleango.order.domain.OrderRepository;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;
import com.cleango.order.dto.CreateOrderRequest;
import com.cleango.order.dto.FeedItem;
import com.cleango.order.dto.OrderParticipants;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ordering, viewing, repeating and cancelling orders by clients. */
@Service
public class OrderService {

  private static final String NUMBER_PREFIX = "CG-";

  private final OrderRepository orders;
  private final CatalogService catalogService;
  private final CleanerService cleanerService;
  private final CompanyService companyService;
  private final OrderAccessPolicy accessPolicy;
  private final OrderViewAssembler assembler;
  private final ApplicationEventPublisher events;
  private final OrderProperties properties;
  private final Clock clock;

  public OrderService(OrderRepository orders, CatalogService catalogService,
      CleanerService cleanerService, CompanyService companyService,
      OrderAccessPolicy accessPolicy, OrderViewAssembler assembler,
      ApplicationEventPublisher events, OrderProperties properties, Clock clock) {
    this.orders = orders;
    this.catalogService = catalogService;
    this.cleanerService = cleanerService;
    this.companyService = companyService;
    this.accessPolicy = accessPolicy;
    this.assembler = assembler;
    this.events = events;
    this.properties = properties;
    this.clock = clock;
  }

  /**
   * Places an order. The price comes from the catalog on the server; the chosen performer must
   * be a verified independent cleaner or an approved company.
   */
  @Transactional
  public OrderView create(AuthenticatedUser client, CreateOrderRequest request) {
    Instant now = clock.instant();
    validateTime(request.scheduledAt(), now);
    validatePerformer(client.id(), request);
    QuoteResponse quote = catalogService.quote(new QuoteRequest(
        request.serviceTypeId(), request.areaSquareMeters(), request.optionIds()));
    List<OrderOption> options = quote.options().stream()
        .map(option -> new OrderOption(option.id(), option.name(), option.price()))
        .toList();
    Order.Draft draft = new Order.Draft(client.id(), quote.serviceTypeId(), quote.serviceName(),
        request.areaSquareMeters(), request.district().trim(), request.street().trim(),
        blankToNull(request.apartment()), request.scheduledAt(), quote.durationMinutes(),
        blankToNull(request.comment()), quote.basePrice(), quote.extraAreaPrice(),
        quote.optionsPrice(), quote.total(), options, request.performerChoice(),
        request.performerChoice() == PerformerChoice.CLEANER ? request.cleanerId() : null,
        request.performerChoice() == PerformerChoice.COMPANY ? request.companyId() : null);
    Order order = orders.save(Order.create(NUMBER_PREFIX + orders.nextNumber(), draft, now));
    events.publishEvent(OrderEventFactory.created(order));
    return assembler.toView(order, client);
  }

  /** Places the same order again at a new time ("повтор заказа в один клик"). */
  @Transactional
  public OrderView repeat(AuthenticatedUser client, long orderId, Instant scheduledAt) {
    Order original = findOwnedByClient(orderId, client.id());
    Set<Long> optionIds = original.getOptions().stream()
        .map(OrderOption::getOptionId)
        .collect(Collectors.toSet());
    PerformerChoice choice = original.getCompanyId() != null ? PerformerChoice.COMPANY
        : original.getCleanerId() != null ? PerformerChoice.CLEANER : original.getTargetType();
    Long cleanerId = choice == PerformerChoice.CLEANER
        ? firstNonNull(original.getCleanerId(), original.getTargetCleanerId()) : null;
    Long companyId = choice == PerformerChoice.COMPANY
        ? firstNonNull(original.getCompanyId(), original.getTargetCompanyId()) : null;
    return create(client, new CreateOrderRequest(original.getServiceTypeId(), optionIds,
        original.getAreaSquareMeters(), original.getDistrict(), original.getStreet(),
        original.getApartment(), scheduledAt, original.getComment(), choice, cleanerId,
        companyId));
  }

  /** Lists the client's orders, newest first, with optional status and period filters. */
  @Transactional(readOnly = true)
  public PageResponse<OrderSummary> listClientOrders(long clientId, OrderStatus status,
      Instant from, Instant to, int page, int size) {
    Page<Order> result = orders.findClientOrders(clientId, status, from, to,
        PageRequest.of(page, size));
    List<OrderSummary> rows = assembler.toSummaries(result.getContent());
    return new PageResponse<>(rows, result.getNumber(), result.getSize(),
        result.getTotalElements(), result.getTotalPages());
  }

  /**
   * Opens an order card.
   *
   * @throws ApiException with status 403 if the user has nothing to do with the order
   */
  @Transactional(readOnly = true)
  public OrderView get(long orderId, AuthenticatedUser viewer) {
    Order order = find(orderId);
    if (!accessPolicy.canView(order, viewer)) {
      throw ApiException.forbidden("error.forbidden");
    }
    return assembler.toView(order, viewer);
  }

  /**
   * Cancels the client's order. Only possible in "Создан" and "Принят"; once the cleaner is on
   * the way the server refuses, whatever the interface shows.
   */
  @Transactional
  public OrderView cancelByClient(AuthenticatedUser client, long orderId, String reason) {
    Order order = findOwnedByClient(orderId, client.id());
    OrderStatus from = order.getStatus();
    Long cleanerId = order.getCleanerId();
    order.cancel(CancelledBy.CLIENT, client.id(), reason.trim(), clock.instant());
    events.publishEvent(OrderEventFactory.statusChanged(order, from, cleanerId, client.id(),
        order.getCancelReason()));
    return assembler.toView(order, client);
  }

  /** Returns the participants of an order. */
  @Transactional(readOnly = true)
  public OrderParticipants getParticipants(long orderId) {
    Order order = find(orderId);
    return new OrderParticipants(order.getId(), order.getNumber(), order.getServiceName(),
        order.getStatus(), order.getClientId(), order.getCleanerId(), order.getCompletedAt());
  }

  /** Returns the feed card of an order if the order is in the open feed right now. */
  @Transactional(readOnly = true)
  public Optional<FeedItem> findOpenFeedItem(long orderId) {
    return orders.findById(orderId)
        .filter(Order::isInOpenFeed)
        .map(assembler::toFeedItem);
  }

  /** Ids of unfinished orders where the user is the client or the cleaner. */
  @Transactional(readOnly = true)
  public List<Long> findActiveOrderIdsOf(long userId) {
    return orders.findActiveOfUser(userId, OrderStatus.ACTIVE).stream()
        .map(Order::getId)
        .toList();
  }

  /** Number of orders per status created in the period. */
  @Transactional(readOnly = true)
  public Map<OrderStatus, Long> countByStatus(Instant from, Instant to) {
    Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
    for (OrderStatus status : OrderStatus.values()) {
      counts.put(status, 0L);
    }
    for (Object[] row : orders.countByStatus(from, to)) {
      counts.put((OrderStatus) row[0], (Long) row[1]);
    }
    return counts;
  }

  private void validateTime(Instant scheduledAt, Instant now) {
    if (scheduledAt.isBefore(now.plus(properties.minLeadTime()))) {
      throw ApiException.badRequest("order.tooSoon", properties.minLeadTime().toMinutes());
    }
    if (scheduledAt.isAfter(now.plus(properties.maxAdvance()))) {
      throw ApiException.badRequest("order.tooFar", properties.maxAdvance().toDays());
    }
  }

  private void validatePerformer(long clientId, CreateOrderRequest request) {
    if (request.performerChoice() == PerformerChoice.CLEANER) {
      validateChosenCleaner(clientId, request.cleanerId());
    } else if (request.performerChoice() == PerformerChoice.COMPANY) {
      validateChosenCompany(clientId, request.companyId());
    }
  }

  private void validateChosenCleaner(long clientId, Long cleanerId) {
    if (cleanerId == null || cleanerId == clientId) {
      throw ApiException.badRequest("order.performerRequired");
    }
    boolean available = cleanerService.findWorkInfo(cleanerId)
        .map(CleanerWorkInfo::mayTakeFeedOrders)
        .orElse(false);
    if (!available) {
      throw ApiException.badRequest("order.cleanerUnavailable");
    }
  }

  private void validateChosenCompany(long clientId, Long companyId) {
    CompanyInfo company = companyId == null ? null
        : companyService.findInfo(companyId).orElse(null);
    if (company == null || !company.operational() || company.ownerId() == clientId) {
      throw ApiException.badRequest("order.companyUnavailable");
    }
  }

  private Order findOwnedByClient(long orderId, long clientId) {
    Order order = find(orderId);
    if (order.getClientId() != clientId) {
      throw ApiException.forbidden("error.forbidden");
    }
    return order;
  }

  private Order find(long orderId) {
    return orders.findById(orderId).orElseThrow(() -> ApiException.notFound("order.notFound"));
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static Long firstNonNull(Long first, Long second) {
    return first != null ? first : second;
  }
}
