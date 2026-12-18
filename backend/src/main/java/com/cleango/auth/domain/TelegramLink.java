package com.cleango.auth.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A one-time link to the bot: it ties a registration to the chat where it was opened. */
@Getter
@Entity
@Table(name = "telegram_links")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TelegramLink extends BaseEntity {

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(nullable = false, unique = true)
  private String token;

  @Column(name = "chat_id")
  private Long chatId;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  public TelegramLink(Long userId, String token, Instant expiresAt) {
    this.userId = userId;
    this.token = token;
    this.expiresAt = expiresAt;
  }

  /** Remembers the chat that opened the link. */
  public void openIn(long chat) {
    chatId = chat;
  }
}
