package com.cleango.auth.telegram;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the Telegram Bot API. The bot token is part of the URL, so URLs must not be logged. */
@Component
public class TelegramClient {

  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
  private static final Duration READ_RESERVE = Duration.ofSeconds(10);

  private final RestClient http;
  private final Duration pollTimeout;

  public TelegramClient(TelegramProperties properties) {
    this.pollTimeout = properties.pollTimeout();
    this.http = RestClient.builder()
        .baseUrl(properties.apiUrl() + "/bot" + properties.botToken())
        // Buffering sends requests with a Content-Length instead of in chunks.
        .requestFactory(new BufferingClientHttpRequestFactory(
            ClientHttpRequestFactoryBuilder.jdk().build(
                ClientHttpRequestFactorySettings.defaults()
                    .withConnectTimeout(CONNECT_TIMEOUT)
                    .withReadTimeout(pollTimeout.plus(READ_RESERVE)))))
        .build();
  }

  private record Reply<T>(boolean ok, T result) {
  }

  private record Bot(@JsonProperty("username") String username) {
  }

  /** Returns the bot's user name, which is needed for links to it. */
  public String username() {
    return call("getMe", Map.of(), new ParameterizedTypeReference<Reply<Bot>>() {}).username();
  }

  /** Waits for new messages; returns an empty list if nobody wrote within the timeout. */
  public List<TelegramUpdate> updates(long offset) {
    return call("getUpdates",
        Map.of("offset", offset, "timeout", pollTimeout.toSeconds(),
            "allowed_updates", List.of("message")),
        new ParameterizedTypeReference<Reply<List<TelegramUpdate>>>() {});
  }

  /** Sends a text and removes the bot's keyboard. */
  public void send(long chatId, String text) {
    sendMessage(chatId, text, Map.of("remove_keyboard", true));
  }

  /** Sends a text with the button that shares the user's own phone number. */
  public void askForContact(long chatId, String text, String button) {
    sendMessage(chatId, text, Map.of(
        "keyboard", List.of(List.of(Map.of("text", button, "request_contact", true))),
        "resize_keyboard", true,
        "one_time_keyboard", true));
  }

  private void sendMessage(long chatId, String text, Map<String, Object> markup) {
    Map<String, Object> body = new HashMap<>();
    body.put("chat_id", chatId);
    body.put("text", text);
    body.put("reply_markup", markup);
    call("sendMessage", body, new ParameterizedTypeReference<Reply<Object>>() {});
  }

  private <T> T call(String method, Map<String, Object> body,
      ParameterizedTypeReference<Reply<T>> type) {
    Reply<T> reply = http.post().uri("/" + method).body(body).retrieve().body(type);
    if (reply == null || !reply.ok()) {
      throw new IllegalStateException("Telegram refused " + method);
    }
    return reply.result();
  }
}
