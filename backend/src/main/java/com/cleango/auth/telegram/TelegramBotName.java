package com.cleango.auth.telegram;

import java.util.Optional;
import org.springframework.stereotype.Component;

/** The bot's user name; known once Telegram has accepted the token. */
@Component
public class TelegramBotName {

  private volatile String name;

  public Optional<String> get() {
    return Optional.ofNullable(name);
  }

  void set(String username) {
    name = username;
  }
}
