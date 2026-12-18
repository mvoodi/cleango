package com.cleango.notification.service;

import com.cleango.common.error.ApiException;
import com.cleango.common.web.PageResponse;
import com.cleango.notification.domain.Notification;
import com.cleango.notification.domain.NotificationRepository;
import com.cleango.notification.domain.NotificationType;
import com.cleango.notification.dto.NotificationPush;
import com.cleango.notification.dto.NotificationView;
import com.cleango.user.service.UserService;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The notification center: stores a notification, pushes it to the user's open pages and, for
 * important events, duplicates it by e-mail. Texts come from {@code notify.*} message keys.
 */
@Service
public class NotificationService {

  private static final Locale RUSSIAN = Locale.forLanguageTag("ru");

  private final NotificationRepository notifications;
  private final RealtimePublisher realtime;
  private final MailGateway mailGateway;
  private final UserService userService;
  private final MessageSource messages;

  public NotificationService(NotificationRepository notifications, RealtimePublisher realtime,
      MailGateway mailGateway, UserService userService, MessageSource messages) {
    this.notifications = notifications;
    this.realtime = realtime;
    this.mailGateway = mailGateway;
    this.userService = userService;
    this.messages = messages;
  }

  /** What to tell: message key prefix, its arguments and where the notification leads. */
  public record Message(NotificationType type, String key, String link, Object... arguments) {
  }

  /** Adds a notification to the center and pushes it to the browser. */
  @Transactional
  public void notify(long userId, Message message) {
    Notification notification = notifications.save(new Notification(userId, message.type(),
        text(message.key() + ".title", message.arguments()),
        text(message.key() + ".body", message.arguments()), message.link()));
    realtime.notification(userId, new NotificationPush(toView(notification),
        notifications.countByUserIdAndReadFalse(userId)));
  }

  /** Same as {@link #notify}, and also sends the text by e-mail. */
  @Transactional
  public void notifyWithEmail(long userId, Message message) {
    notify(userId, message);
    String email = userService.getSummary(userId).email();
    mailGateway.send(email, "cleanGo: " + text(message.key() + ".title", message.arguments()),
        text(message.key() + ".body", message.arguments()));
  }

  /** Lists the user's notifications, newest first. */
  @Transactional(readOnly = true)
  public PageResponse<NotificationView> list(long userId, int page, int size) {
    return PageResponse.of(notifications.findByUserIdOrderByCreatedAtDesc(
        userId, PageRequest.of(page, size)), this::toView);
  }

  /** Number of unread notifications for the badge. */
  @Transactional(readOnly = true)
  public long unreadCount(long userId) {
    return notifications.countByUserIdAndReadFalse(userId);
  }

  /** Marks one notification as read. */
  @Transactional
  public void markRead(long userId, long notificationId) {
    notifications.findByIdAndUserId(notificationId, userId)
        .orElseThrow(() -> ApiException.notFound("notification.notFound"))
        .markRead();
  }

  /** Marks all notifications of the user as read. */
  @Transactional
  public void markAllRead(long userId) {
    notifications.markAllRead(userId);
  }

  private String text(String key, Object... arguments) {
    return messages.getMessage(key, arguments, RUSSIAN);
  }

  private NotificationView toView(Notification notification) {
    return new NotificationView(notification.getId(), notification.getType(),
        notification.getTitle(), notification.getBody(), notification.getLink(),
        notification.isRead(), notification.getCreatedAt());
  }
}
