package com.cleango.common.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cleango.common.error.ApiException;
import com.cleango.testing.MutableClock;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

  private final MutableClock clock = new MutableClock();
  private final RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(10), clock);

  @Test
  void blocksAfterTheLimitWithinTheWindow() {
    limiter.consume("login:a");
    limiter.consume("login:a");
    limiter.consume("login:a");

    assertThatThrownBy(() -> limiter.consume("login:a")).isInstanceOf(ApiException.class);
    assertThatCode(() -> limiter.consume("login:b")).doesNotThrowAnyException();
  }

  @Test
  void attemptsExpireWithTheWindowAndResetClearsThem() {
    limiter.consume("k");
    limiter.consume("k");
    limiter.consume("k");
    clock.advance(Duration.ofMinutes(11));
    assertThatCode(() -> limiter.consume("k")).doesNotThrowAnyException();

    limiter.reset("k");
    limiter.consume("k");
    limiter.consume("k");
    assertThatCode(() -> limiter.consume("k")).doesNotThrowAnyException();
  }
}
