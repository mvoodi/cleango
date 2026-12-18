package com.cleango.common.text;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PhoneNumbersTest {

  @Test
  void normalizeRemovesFormatting() {
    assertThat(PhoneNumbers.normalize(" +996 (700) 12-34-56 ")).isEqualTo("+996700123456");
  }

  @Test
  void validatesInternationalFormat() {
    assertThat(PhoneNumbers.isValid("+996700123456")).isTrue();
    assertThat(PhoneNumbers.isValid("0700123456")).isFalse();
    assertThat(PhoneNumbers.isValid("+99670")).isFalse();
  }

  @Test
  void maskHidesTheMiddle() {
    assertThat(PhoneNumbers.mask("+996700123456")).isEqualTo("+996 *** *** *56");
  }
}
