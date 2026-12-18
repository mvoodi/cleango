package com.cleango.notification.service;

import com.cleango.notification.domain.NotificationType;
import com.cleango.notification.service.NotificationService.Message;
import com.cleango.support.event.TicketMessagePostedEvent;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells ticket participants about new messages and refreshes open chats in real time. */
@Component
public class SupportNotificationListener {

  private final NotificationService notifications;
  private final RealtimePublisher realtime;

  public SupportNotificationListener(NotificationService notifications,
      RealtimePublisher realtime) {
    this.notifications = notifications;
    this.realtime = realtime;
  }

  /** Sends a notification and a chat refresh signal to every recipient. */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onMessage(TicketMessagePostedEvent event) {
    for (Long recipientId : event.recipientIds()) {
      notifications.notify(recipientId, new Message(NotificationType.SUPPORT,
          "notify.support.message", "/support/" + event.ticketId(), event.subject()));
      realtime.supportUpdate(recipientId, Map.of("ticketId", event.ticketId()));
    }
  }
}
