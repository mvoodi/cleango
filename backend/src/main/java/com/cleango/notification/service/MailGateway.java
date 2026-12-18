package com.cleango.notification.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Sends e-mail through SMTP. With {@code cleango.mail.enabled=false} the letter is only logged,
 * so the application also runs without a mail server. A failed letter never breaks the business
 * action that caused it.
 */
@Slf4j
@Component
public class MailGateway {

  private static final String DEMO_DOMAIN = ".local";

  private final JavaMailSender mailSender;
  private final boolean enabled;
  private final String from;
  private final boolean realMailbox;

  public MailGateway(
      JavaMailSender mailSender,
      @Value("${cleango.mail.enabled}") boolean enabled,
      @Value("${cleango.mail.from}") String from,
      @Value("${cleango.mail.real-mailbox}") boolean realMailbox) {
    this.mailSender = mailSender;
    this.enabled = enabled;
    this.from = from;
    this.realMailbox = realMailbox;
  }

  /** Sends a plain-text letter. */
  public void send(String to, String subject, String text) {
    if (!enabled || (realMailbox && to.endsWith(DEMO_DOMAIN))) {
      log.info("[DEMO MAIL] to {}: {} | {}", to, subject, text);
      return;
    }
    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
      helper.setFrom(from);
      helper.setTo(to);
      helper.setSubject(subject);
      helper.setText(text, false);
      mailSender.send(message);
    } catch (MessagingException | MailException exception) {
      log.warn("Could not send e-mail to {}: {}", to, exception.getMessage());
    }
  }
}
