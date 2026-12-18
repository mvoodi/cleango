package com.cleango.common.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides a single UTC clock. Services take the time from it instead of calling
 * {@code Instant.now()} so that time-dependent rules can be tested deterministically.
 */
@Configuration
public class ClockConfig {

  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}
