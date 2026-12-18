package com.cleango.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Demo SMS provider required by the specification: instead of sending, it writes the message to
 * the application log, where the code can be read during a demonstration.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "cleango.sms.provider", havingValue = "log", matchIfMissing = true)
public class LoggingSmsGateway implements SmsGateway {

  @Override
  public void send(String phone, String text) {
    log.info("[DEMO SMS] to {}: {}", phone, text);
  }
}
