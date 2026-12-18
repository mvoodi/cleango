package com.cleango.notification.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** An entry of the notification center. */
@Getter
@Entity
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private NotificationType type;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String body;

  /** Path inside the web client to open, for example {@code /orders/15}. */
  private String link;

  @Column(name = "is_read", nullable = false)
  private boolean read;

  public Notification(Long userId, NotificationType type, String title, String body,
      String link) {
    this.userId = userId;
    this.type = type;
    this.title = title;
    this.body = body;
    this.link = link;
  }

  public void markRead() {
    read = true;
  }
}
