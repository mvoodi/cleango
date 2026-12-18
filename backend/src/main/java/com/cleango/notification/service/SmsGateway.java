package com.cleango.notification.service;

/**
 * Sends SMS messages. The platform talks to the SMS provider only through this adapter, so a
 * real provider can be plugged in by adding one implementation without touching business code.
 */
public interface SmsGateway {

  /** Sends a text message to a phone number in international format. */
  void send(String phone, String text);
}
