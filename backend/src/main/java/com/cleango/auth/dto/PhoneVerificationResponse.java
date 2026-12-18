package com.cleango.auth.dto;

/**
 * How to confirm the phone. With {@link Method#TELEGRAM} the user opens {@code telegramUrl} and
 * the page follows the result by {@code telegramToken}; with {@link Method#SMS} a code was sent.
 */
public record PhoneVerificationResponse(Method method, boolean phoneVerified,
    boolean emailVerified, String telegramUrl, String telegramToken) {

  /** Ways to confirm a phone number. */
  public enum Method { TELEGRAM, SMS }
}
