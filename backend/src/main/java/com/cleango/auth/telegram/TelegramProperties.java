package com.cleango.auth.telegram;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings of the bot. Without a token the platform falls back to codes by SMS. */
@ConfigurationProperties("cleango.telegram")
public record TelegramProperties(
    String botToken, String apiUrl, Duration linkTtl, Duration pollTimeout) {

  public boolean enabled() {
    return botToken != null && !botToken.isBlank();
  }
}
