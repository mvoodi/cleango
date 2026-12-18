package com.cleango.auth.telegram;

import com.cleango.auth.service.TelegramVerificationService;
import com.cleango.auth.service.TelegramVerificationService.ContactResult;
import com.cleango.auth.telegram.TelegramUpdate.Message;
import java.util.Locale;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Reads messages to the bot with long polling, so it works behind NAT and on a laptop without a
 * public address. Does nothing when no bot token is configured.
 */
@Slf4j
@Component
public class TelegramBot implements SmartLifecycle {

  private static final Locale RUSSIAN = Locale.forLanguageTag("ru");
  private static final String START = "/start";
  private static final long RETRY_PAUSE_MS = 5000;

  private final TelegramProperties properties;
  private final TelegramClient client;
  private final TelegramVerificationService verification;
  private final TelegramBotName botName;
  private final MessageSource messages;
  private volatile Thread worker;

  public TelegramBot(TelegramProperties properties, TelegramClient client,
      TelegramVerificationService verification, TelegramBotName botName,
      MessageSource messages) {
    this.properties = properties;
    this.client = client;
    this.verification = verification;
    this.botName = botName;
    this.messages = messages;
  }

  @Override
  public void start() {
    if (properties.enabled()) {
      worker = Thread.ofVirtual().name("telegram-bot").start(this::run);
    }
  }

  @Override
  public void stop() {
    Thread running = worker;
    worker = null;
    if (running != null) {
      running.interrupt();
    }
  }

  @Override
  public boolean isRunning() {
    return worker != null;
  }

  private void run() {
    long offset = 0;
    while (worker == Thread.currentThread()) {
      try {
        if (botName.get().isEmpty()) {
          botName.set(client.username());
          log.info("Telegram bot @{} is ready", botName.get().orElseThrow());
        }
        for (TelegramUpdate update : client.updates(offset)) {
          offset = update.updateId() + 1;
          handleSafely(update);
        }
      } catch (RuntimeException exception) {
        // The exception text may contain the URL with the bot token, so only its type is logged.
        if (worker == Thread.currentThread()) {
          log.warn("Telegram is not available: {}", exception.getClass().getSimpleName());
          pause();
        }
      }
    }
  }

  /** One bad message must not stop the bot or be read again and again. */
  private void handleSafely(TelegramUpdate update) {
    try {
      handle(update);
    } catch (RuntimeException exception) {
      log.warn("Could not handle a Telegram message: {}", exception.getClass().getSimpleName());
    }
  }

  private void handle(TelegramUpdate update) {
    Message message = update.message();
    if (message == null || message.from() == null || !"private".equals(message.chat().type())) {
      return;
    }
    long chatId = message.chat().id();
    if (message.contact() != null) {
      boolean own = Long.valueOf(message.from().id()).equals(message.contact().userId());
      ContactResult result = own
          ? verification.confirmContact(chatId, message.contact().phoneNumber())
          : ContactResult.FOREIGN_CONTACT;
      reply(chatId, result);
    } else if (message.text() != null && message.text().startsWith(START)) {
      open(chatId, message.text().substring(START.length()).trim());
    } else {
      client.send(chatId, text("telegram.help"));
    }
  }

  private void open(long chatId, String token) {
    Optional<String> phone = verification.open(token, chatId);
    if (phone.isPresent()) {
      client.askForContact(chatId, text("telegram.ask", phone.get()), text("telegram.button"));
    } else {
      client.send(chatId, text(token.isEmpty() ? "telegram.help" : "telegram.expired"));
    }
  }

  private void reply(long chatId, ContactResult result) {
    switch (result) {
      case CONFIRMED -> client.send(chatId, text("telegram.confirmed"));
      case WRONG_PHONE -> client.send(chatId, text("telegram.wrongPhone"));
      case FOREIGN_CONTACT ->
          client.askForContact(chatId, text("telegram.foreign"), text("telegram.button"));
      default -> client.send(chatId, text("telegram.expired"));
    }
  }

  private String text(String key, Object... arguments) {
    return messages.getMessage(key, arguments, RUSSIAN);
  }

  private void pause() {
    try {
      Thread.sleep(RETRY_PAUSE_MS);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }
}
