package com.cleango.auth.dto;

/** Whether the phone was confirmed in the bot and whether the link still works. */
public record TelegramLinkStatus(boolean phoneVerified, boolean expired) {
}
