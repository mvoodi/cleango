package com.cleango.common.text;

import java.util.regex.Pattern;

/** Normalization and masking of phone numbers in international format. */
public final class PhoneNumbers {

  private static final Pattern INTERNATIONAL = Pattern.compile("\\+\\d{10,15}");
  private static final Pattern FORMATTING = Pattern.compile("[\\s()\\-]");
  private static final int VISIBLE_TAIL = 2;
  private static final int VISIBLE_HEAD = 4;

  private PhoneNumbers() {
  }

  /** Strips spaces, brackets and dashes: {@code +996 (700) 12-34-56} to {@code +996700123456}. */
  public static String normalize(String phone) {
    return phone == null ? null : FORMATTING.matcher(phone.trim()).replaceAll("");
  }

  public static boolean isValid(String normalizedPhone) {
    return normalizedPhone != null && INTERNATIONAL.matcher(normalizedPhone).matches();
  }

  /**
   * Hides the middle of a number before the other side of an order may see it, for example
   * {@code +996 *** *** *56}.
   */
  public static String mask(String phone) {
    if (phone == null || phone.length() <= VISIBLE_HEAD + VISIBLE_TAIL) {
      return phone;
    }
    String head = phone.substring(0, VISIBLE_HEAD);
    String tail = phone.substring(phone.length() - VISIBLE_TAIL);
    return head + " *** *** *" + tail;
  }
}
