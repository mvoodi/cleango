package com.cleango.cleaner.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Personal identification number (ПИН) from a Kyrgyz ID card: 14 digits, where the first digit
 * is the sex (1 or 2), the next eight are the birth date as DDMMYYYY and the last five are a
 * serial number. Checking the embedded date against the entered birth date catches typos and
 * someone else's number before the administrator looks at the photos.
 */
public final class PersonalIdNumber {

  private static final Pattern FORMAT = Pattern.compile("[12]\\d{13}");
  private static final DateTimeFormatter EMBEDDED_DATE = DateTimeFormatter.ofPattern("ddMMyyyy");
  private static final int DATE_START = 1;
  private static final int DATE_END = 9;

  private PersonalIdNumber() {
  }

  /** Whether the number has the right shape: 14 digits starting with 1 or 2. */
  public static boolean hasValidFormat(String number) {
    return number != null && FORMAT.matcher(number).matches();
  }

  /** Whether the birth date written inside the number equals the given date. */
  public static boolean matchesBirthDate(String number, LocalDate birthDate) {
    if (!hasValidFormat(number) || birthDate == null) {
      return false;
    }
    return number.substring(DATE_START, DATE_END).equals(birthDate.format(EMBEDDED_DATE));
  }
}
