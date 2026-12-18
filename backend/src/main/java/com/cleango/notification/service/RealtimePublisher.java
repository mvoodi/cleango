package com.cleango.notification.service;

import com.cleango.notification.dto.FeedUpdatePush;
import com.cleango.notification.dto.NotificationPush;
import com.cleango.notification.dto.OrderUpdatePush;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/** Sends real-time events to browsers over the STOMP broker. */
@Component
public class RealtimePublisher {

  static final String NOTIFICATIONS_QUEUE = "/queue/notifications";
  static final String ORDERS_QUEUE = "/queue/orders";
  static final String SUPPORT_QUEUE = "/queue/support";
  static final String FEED_TOPIC = "/topic/feed";

  private final SimpMessagingTemplate template;

  public RealtimePublisher(SimpMessagingTemplate template) {
    this.template = template;
  }

  /** Delivers a new notification to the user's open pages. */
  public void notification(long userId, NotificationPush push) {
    template.convertAndSendToUser(String.valueOf(userId), NOTIFICATIONS_QUEUE, push);
  }

  /** Tells the user's open pages that an order changed. */
  public void orderUpdate(long userId, OrderUpdatePush push) {
    template.convertAndSendToUser(String.valueOf(userId), ORDERS_QUEUE, push);
  }

  /** Tells the user's open pages that a support ticket has a new message. */
  public void supportUpdate(long userId, Object payload) {
    template.convertAndSendToUser(String.valueOf(userId), SUPPORT_QUEUE, payload);
  }

  /** Updates the shared order feed of all cleaners and companies. */
  public void feed(FeedUpdatePush push) {
    template.convertAndSend(FEED_TOPIC, push);
  }
}
