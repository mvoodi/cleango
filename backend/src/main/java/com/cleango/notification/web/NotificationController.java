package com.cleango.notification.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.notification.dto.NotificationView;
import com.cleango.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Notification center of the signed-in user. */
@Tag(name = "Уведомления")
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService notificationService;

  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @GetMapping
  public PageResponse<NotificationView> list(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return notificationService.list(user.id(), page, size);
  }

  @GetMapping("/unread-count")
  public Map<String, Long> unreadCount(@AuthenticationPrincipal AuthenticatedUser user) {
    return Map.of("count", notificationService.unreadCount(user.id()));
  }

  @PostMapping("/{id}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markRead(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
    notificationService.markRead(user.id(), id);
  }

  @PostMapping("/read-all")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markAllRead(@AuthenticationPrincipal AuthenticatedUser user) {
    notificationService.markAllRead(user.id());
  }
}
