package com.cleango.notification.service;

import com.cleango.company.dto.CompanyInfo;
import com.cleango.company.service.CompanyService;
import com.cleango.notification.domain.NotificationType;
import com.cleango.notification.dto.FeedUpdatePush;
import com.cleango.notification.dto.OrderUpdatePush;
import com.cleango.notification.service.NotificationService.Message;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;
import com.cleango.order.event.OrderChangedEvent;
import com.cleango.order.event.OrderChangedEvent.Kind;
import com.cleango.order.service.OrderService;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Reacts to order events after the order transaction has committed: refreshes the open pages
 * of everyone involved, updates the shared feed and writes notifications. The order module does
 * not know about any of this (section 4.3.2 of the specification).
 */
@Component
public class OrderNotificationListener {

  private final RealtimePublisher realtime;
  private final NotificationService notifications;
  private final OrderService orderService;
  private final CompanyService companyService;

  public OrderNotificationListener(RealtimePublisher realtime, NotificationService notifications,
      OrderService orderService, CompanyService companyService) {
    this.realtime = realtime;
    this.notifications = notifications;
    this.orderService = orderService;
    this.companyService = companyService;
  }

  /** Handles one order event. */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onOrderChanged(OrderChangedEvent event) {
    pushOrderUpdate(event);
    updateFeed(event);
    switch (event.kind()) {
      case CREATED -> onCreated(event);
      case STATUS_CHANGED -> onStatusChanged(event);
      case REASSIGNED -> onReassigned(event);
      case OFFER_DECLINED -> notifications.notify(event.clientId(),
          message(NotificationType.ORDER, "notify.order.offerDeclined", event));
      default -> throw new IllegalStateException("Unknown kind " + event.kind());
    }
  }

  private void pushOrderUpdate(OrderChangedEvent event) {
    OrderUpdatePush push = new OrderUpdatePush(event.orderId(), event.number(),
        event.toStatus(), event.kind().name());
    involvedUsers(event).forEach(userId -> realtime.orderUpdate(userId, push));
  }

  private void updateFeed(OrderChangedEvent event) {
    boolean feedRelevant = event.kind() == Kind.CREATED || event.kind() == Kind.OFFER_DECLINED
        || event.fromStatus() == OrderStatus.CREATED || event.toStatus() == OrderStatus.CREATED;
    if (!feedRelevant) {
      return;
    }
    orderService.findOpenFeedItem(event.orderId()).ifPresentOrElse(
        item -> realtime.feed(new FeedUpdatePush(FeedUpdatePush.Type.ADDED, event.orderId(),
            item)),
        () -> realtime.feed(new FeedUpdatePush(FeedUpdatePush.Type.REMOVED, event.orderId(),
            null)));
  }

  private void onCreated(OrderChangedEvent event) {
    notifications.notifyWithEmail(event.clientId(),
        message(NotificationType.ORDER, "notify.order.created", event));
    if (event.targetType() == PerformerChoice.CLEANER && event.targetCleanerId() != null) {
      notifications.notify(event.targetCleanerId(),
          message(NotificationType.OFFER, "notify.order.offer", event));
    }
    companyOwner(event.targetCompanyId()).ifPresent(ownerId -> notifications.notify(ownerId,
        message(NotificationType.ORDER, "notify.order.forCompany", event)));
  }

  private void onStatusChanged(OrderChangedEvent event) {
    switch (event.toStatus()) {
      case ACCEPTED -> {
        notifications.notify(event.clientId(),
            message(NotificationType.ORDER, "notify.order.accepted", event));
        if (event.companyId() != null && event.cleanerId() != null) {
          notifications.notify(event.cleanerId(),
              message(NotificationType.ORDER, "notify.order.assigned", event));
        }
      }
      case CREATED -> onReleased(event);
      case EN_ROUTE -> notifications.notify(event.clientId(),
          message(NotificationType.ORDER, "notify.order.enRoute", event));
      case IN_PROGRESS -> notifications.notify(event.clientId(),
          message(NotificationType.ORDER, "notify.order.inProgress", event));
      case COMPLETED -> {
        notifications.notify(event.clientId(),
            message(NotificationType.ORDER, "notify.order.completed", event));
        notifications.notify(event.cleanerId(),
            message(NotificationType.ORDER, "notify.order.rateClient", event));
      }
      case CANCELLED -> onCancelled(event);
      default -> throw new IllegalStateException("Unknown status " + event.toStatus());
    }
  }

  private void onReleased(OrderChangedEvent event) {
    notifications.notify(event.clientId(),
        message(NotificationType.ORDER, "notify.order.released", event));
    if (event.previousCleanerId() != null
        && !Objects.equals(event.previousCleanerId(), event.actorId())) {
      notifications.notify(event.previousCleanerId(),
          message(NotificationType.ORDER, "notify.order.unassigned", event));
    }
    companyOwner(event.targetCompanyId())
        .filter(ownerId -> !ownerId.equals(event.actorId()))
        .ifPresent(ownerId -> notifications.notify(ownerId,
            message(NotificationType.ORDER, "notify.order.releasedForCompany", event)));
  }

  private void onCancelled(OrderChangedEvent event) {
    Message cancelled = new Message(NotificationType.ORDER, "notify.order.cancelled",
        link(event), event.number(), event.reason());
    Stream.of(event.clientId(), event.previousCleanerId())
        .filter(Objects::nonNull)
        .filter(userId -> !userId.equals(event.actorId()))
        .distinct()
        .forEach(userId -> notifications.notifyWithEmail(userId, cancelled));
    companyOwner(event.targetCompanyId())
        .filter(ownerId -> !ownerId.equals(event.actorId()))
        .ifPresent(ownerId -> notifications.notify(ownerId, cancelled));
  }

  private void onReassigned(OrderChangedEvent event) {
    notifications.notify(event.cleanerId(),
        message(NotificationType.ORDER, "notify.order.assigned", event));
    if (event.previousCleanerId() != null) {
      notifications.notify(event.previousCleanerId(),
          message(NotificationType.ORDER, "notify.order.unassigned", event));
    }
    notifications.notify(event.clientId(),
        message(NotificationType.ORDER, "notify.order.reassigned", event));
  }

  private Set<Long> involvedUsers(OrderChangedEvent event) {
    Set<Long> users = new LinkedHashSet<>();
    Stream.of(event.clientId(), event.cleanerId(), event.previousCleanerId(),
            event.targetCleanerId())
        .filter(Objects::nonNull)
        .forEach(users::add);
    Stream.of(event.companyId(), event.targetCompanyId())
        .filter(Objects::nonNull)
        .distinct()
        .forEach(companyId -> companyOwner(companyId).ifPresent(users::add));
    return users;
  }

  private Optional<Long> companyOwner(Long companyId) {
    return companyId == null ? Optional.empty()
        : companyService.findInfo(companyId).map(CompanyInfo::ownerId);
  }

  private static Message message(NotificationType type, String key, OrderChangedEvent event) {
    return new Message(type, key, link(event), event.number());
  }

  private static String link(OrderChangedEvent event) {
    return "/orders/" + event.orderId();
  }
}
