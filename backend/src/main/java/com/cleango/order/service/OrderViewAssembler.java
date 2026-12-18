package com.cleango.order.service;

import com.cleango.cleaner.dto.CleanerWorkInfo;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.text.PhoneNumbers;
import com.cleango.company.dto.CompanyInfo;
import com.cleango.company.service.CompanyService;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.OrderOption;
import com.cleango.order.domain.OrderStatusChange;
import com.cleango.order.dto.FeedItem;
import com.cleango.order.dto.OrderOptionView;
import com.cleango.order.dto.OrderParty;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import com.cleango.order.dto.StatusChangeView;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/** Builds order DTOs, hiding the address and phones from those who may not see them yet. */
@Component
public class OrderViewAssembler {

  private final UserService userService;
  private final CleanerService cleanerService;
  private final CompanyService companyService;
  private final OrderAccessPolicy accessPolicy;
  private final MessageSource messages;

  public OrderViewAssembler(UserService userService, CleanerService cleanerService,
      CompanyService companyService, OrderAccessPolicy accessPolicy, MessageSource messages) {
    this.userService = userService;
    this.cleanerService = cleanerService;
    this.companyService = companyService;
    this.accessPolicy = accessPolicy;
    this.messages = messages;
  }

  /** Builds the full card of an order for the viewer. */
  public OrderView toView(Order order, AuthenticatedUser viewer) {
    boolean fullAccess = accessPolicy.hasFullAccess(order, viewer);
    Map<Long, UserSummary> people = userService.getSummaries(peopleOf(order));
    UserSummary client = people.get(order.getClientId());
    OrderParty clientParty = new OrderParty(client.id(), client.fullName(),
        fullAccess ? client.phone() : PhoneNumbers.mask(client.phone()),
        client.clientRating(), client.clientRatingCount());
    String companyName = order.getCompanyId() == null ? null
        : companyService.findInfo(order.getCompanyId()).map(CompanyInfo::name).orElse(null);
    return new OrderView(order.getId(), order.getNumber(), order.getStatus(),
        order.getServiceTypeId(), order.getServiceName(), order.getAreaSquareMeters(),
        order.getOptions().stream().map(this::toOptionView).toList(), order.getBasePrice(),
        order.getExtraAreaPrice(), order.getOptionsPrice(), order.getPrice(),
        order.getScheduledAt(), order.getDurationMinutes(), order.getDistrict(),
        fullAccess ? order.getStreet() : null, fullAccess ? order.getApartment() : null,
        !fullAccess, order.getComment(), order.getTargetType(), clientParty,
        cleanerParty(order, people), order.getCompanyId(), companyName,
        order.getCancelReason(), order.getCancelledBy(),
        order.getStatus().isCancellableByClient(), order.getAcceptedAt(),
        order.getCompletedAt(), order.getCreatedAt(), history(order, people));
  }

  /** Builds list rows for several orders with one lookup of names. */
  public List<OrderSummary> toSummaries(Collection<Order> orders) {
    Set<Long> cleanerIds = new HashSet<>();
    orders.stream().map(Order::getCleanerId).filter(Objects::nonNull).forEach(cleanerIds::add);
    Map<Long, UserSummary> cleaners = userService.getSummaries(cleanerIds);
    return orders.stream().map(order -> {
      UserSummary cleaner = order.getCleanerId() == null ? null
          : cleaners.get(order.getCleanerId());
      return new OrderSummary(order.getId(), order.getNumber(), order.getStatus(),
          order.getServiceName(), order.getAreaSquareMeters(), order.getScheduledAt(),
          order.getDurationMinutes(), order.getDistrict(), order.getPrice(),
          order.getTargetType(), order.getCleanerId(),
          cleaner == null ? null : cleaner.fullName(), order.getCompanyId());
    }).toList();
  }

  /** Builds feed cards: district only, no address and no phone. */
  public List<FeedItem> toFeedItems(Collection<Order> orders) {
    Map<Long, UserSummary> clients = userService.getSummaries(
        orders.stream().map(Order::getClientId).toList());
    return orders.stream()
        .map(order -> toFeedItem(order, clients.get(order.getClientId())))
        .toList();
  }

  /** Builds one feed card. */
  public FeedItem toFeedItem(Order order) {
    return toFeedItem(order, userService.getSummary(order.getClientId()));
  }

  private FeedItem toFeedItem(Order order, UserSummary client) {
    return new FeedItem(order.getId(), order.getNumber(), order.getServiceTypeId(),
        order.getServiceName(), order.getAreaSquareMeters(),
        order.getOptions().stream().map(OrderOption::getName).toList(),
        order.getScheduledAt(), order.getDurationMinutes(), order.getDistrict(),
        order.getPrice(), order.getComment(), client.clientRating(), order.getTargetType());
  }

  private OrderParty cleanerParty(Order order, Map<Long, UserSummary> people) {
    if (order.getCleanerId() == null) {
      return null;
    }
    UserSummary cleaner = people.get(order.getCleanerId());
    CleanerWorkInfo work = cleanerService.findWorkInfo(order.getCleanerId()).orElse(null);
    return new OrderParty(cleaner.id(), cleaner.fullName(), cleaner.phone(),
        work == null ? null : work.rating(), work == null ? 0 : work.ratingCount());
  }

  private List<StatusChangeView> history(Order order, Map<Long, UserSummary> people) {
    String system = messages.getMessage("order.actor.system", null,
        LocaleContextHolder.getLocale());
    return order.getHistory().stream().map(change -> new StatusChangeView(
        change.getFromStatus(), change.getToStatus(),
        change.getChangedBy() == null ? system : nameOf(people, change.getChangedBy()),
        change.getNote(), change.getChangedAt())).toList();
  }

  private String nameOf(Map<Long, UserSummary> people, Long userId) {
    UserSummary person = people.get(userId);
    return person == null ? null : person.fullName();
  }

  private Set<Long> peopleOf(Order order) {
    Set<Long> ids = new HashSet<>();
    ids.add(order.getClientId());
    Stream.concat(Stream.of(order.getCleanerId()),
            order.getHistory().stream().map(OrderStatusChange::getChangedBy))
        .filter(Objects::nonNull)
        .forEach(ids::add);
    return ids;
  }

  private OrderOptionView toOptionView(OrderOption option) {
    return new OrderOptionView(option.getOptionId(), option.getName(), option.getPrice());
  }
}
