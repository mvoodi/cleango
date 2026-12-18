package com.cleango.auth.telegram;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The part of a Telegram update that the bot needs. */
public record TelegramUpdate(@JsonProperty("update_id") long updateId, Message message) {

  /** A message to the bot. */
  public record Message(Sender from, Chat chat, String text, Contact contact) {
  }

  /** The Telegram user who wrote the message. */
  public record Sender(long id) {
  }

  /** Where the message was written. */
  public record Chat(long id, String type) {
  }

  /** A shared contact; {@code userId} is present if it belongs to a Telegram user. */
  public record Contact(
      @JsonProperty("phone_number") String phoneNumber, @JsonProperty("user_id") Long userId) {
  }
}
