package com.cleango.testing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** A local stand-in for the Telegram Bot API: hands out updates and keeps the bot's answers. */
public class FakeTelegram {

  private final ObjectMapper json = new ObjectMapper();
  private final BlockingQueue<Map<String, Object>> updates = new LinkedBlockingQueue<>();
  private final BlockingQueue<JsonNode> answers = new LinkedBlockingQueue<>();
  private final AtomicLong updateIds = new AtomicLong();
  private final HttpServer server;

  public FakeTelegram() {
    try {
      server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
    server.createContext("/", this::handle);
    server.start();
  }

  public String url() {
    return "http://localhost:" + server.getAddress().getPort();
  }

  /** A user writes a text to the bot. */
  public void text(long userId, String text) {
    message(userId, Map.of("text", text));
  }

  /** A user shares a contact, the own one or somebody else's. */
  public void contact(long userId, long contactUserId, String phone) {
    message(userId, Map.of("contact", Map.of("phone_number", phone, "user_id", contactUserId)));
  }

  /** Waits for the bot's next answer. */
  public JsonNode nextAnswer() throws InterruptedException {
    JsonNode answer = answers.poll(20, TimeUnit.SECONDS);
    if (answer == null) {
      throw new AssertionError("The bot did not answer");
    }
    return answer;
  }

  private void message(long userId, Map<String, Object> content) {
    Map<String, Object> message = new HashMap<>(content);
    message.put("message_id", 1);
    message.put("from", Map.of("id", userId, "is_bot", false));
    message.put("chat", Map.of("id", userId, "type", "private"));
    updates.add(Map.of("update_id", updateIds.incrementAndGet(), "message", message));
  }

  private void handle(HttpExchange exchange) throws IOException {
    String path = exchange.getRequestURI().getPath();
    JsonNode body = json.readTree(exchange.getRequestBody());
    Object result;
    if (path.endsWith("/getMe")) {
      result = Map.of("id", 1, "is_bot", true, "username", "cleango_test_bot");
    } else if (path.endsWith("/getUpdates")) {
      result = nextUpdate();
    } else {
      answers.add(body);
      result = Map.of("message_id", 2);
    }
    byte[] reply = json.writeValueAsString(Map.of("ok", true, "result", result))
        .getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "application/json");
    exchange.sendResponseHeaders(200, reply.length);
    exchange.getResponseBody().write(reply);
    exchange.close();
  }

  private List<Map<String, Object>> nextUpdate() {
    try {
      Map<String, Object> update = updates.poll(200, TimeUnit.MILLISECONDS);
      return update == null ? List.of() : List.of(update);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return List.of();
    }
  }
}
