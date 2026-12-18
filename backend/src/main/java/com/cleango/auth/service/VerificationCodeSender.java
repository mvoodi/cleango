package com.cleango.auth.service;

import com.cleango.notification.service.MailGateway;
import com.cleango.notification.service.SmsGateway;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** Delivers one-time codes by SMS or e-mail with texts from the message resources. */
@Component
public class VerificationCodeSender {

  private static final Locale RUSSIAN = Locale.forLanguageTag("ru");

  private final SmsGateway smsGateway;
  private final MailGateway mailGateway;
  private final MessageSource messages;

  public VerificationCodeSender(
      SmsGateway smsGateway, MailGateway mailGateway, MessageSource messages) {
    this.smsGateway = smsGateway;
    this.mailGateway = mailGateway;
    this.messages = messages;
  }

  /** Sends the phone confirmation code by SMS. */
  public void sendPhoneCode(String phone, String code, long minutesValid) {
    smsGateway.send(phone, text("otp.sms.text", code, minutesValid));
  }

  /** Sends the e-mail confirmation code. */
  public void sendEmailCode(String email, String code, long minutesValid) {
    mailGateway.send(email, text("otp.email.subject"), text("otp.email.text", code, minutesValid));
  }

  /** Sends the password recovery code. */
  public void sendPasswordResetCode(String email, String code, long minutesValid) {
    mailGateway.send(email, text("otp.reset.subject"), text("otp.reset.text", code, minutesValid));
  }

  private String text(String key, Object... arguments) {
    return messages.getMessage(key, arguments, RUSSIAN);
  }
}
