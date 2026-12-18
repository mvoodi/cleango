package com.cleango.cleaner.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PersonalIdNumberTest {

  @Test
  void acceptsFourteenDigitsStartingWithOneOrTwo() {
    assertThat(PersonalIdNumber.hasValidFormat("21403199500123")).isTrue();
    assertThat(PersonalIdNumber.hasValidFormat("10508199800456")).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"31403199500123", "2140319950012", "214031995001234", "2140319950012a"})
  void rejectsWrongShape(String number) {
    assertThat(PersonalIdNumber.hasValidFormat(number)).isFalse();
  }

  @Test
  void birthDateMustMatchTheDigitsInside() {
    assertThat(PersonalIdNumber.matchesBirthDate("21403199500123", LocalDate.of(1995, 3, 14)))
        .isTrue();
    assertThat(PersonalIdNumber.matchesBirthDate("21403199500123", LocalDate.of(1995, 4, 14)))
        .isFalse();
    assertThat(PersonalIdNumber.matchesBirthDate(null, LocalDate.of(1995, 3, 14))).isFalse();
  }
}
