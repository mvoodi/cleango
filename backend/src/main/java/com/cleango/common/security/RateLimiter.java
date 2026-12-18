package com.cleango.common.security;

import com.cleango.common.error.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Sliding-window limit for sensitive actions such as sign-in and sending codes: at most
 * {@code max-attempts} attempts per key within {@code window}. Kept in memory because the
 * platform runs as a single instance (see the deployment section of the specification).
 */
@Component
public class RateLimiter {

  private final int maxAttempts;
  private final Duration window;
  private final Clock clock;
  private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

  public RateLimiter(
      @Value("${cleango.rate-limit.max-attempts}") int maxAttempts,
      @Value("${cleango.rate-limit.window}") Duration window,
      Clock clock) {
    this.maxAttempts = maxAttempts;
    this.window = window;
    this.clock = clock;
  }

  /**
   * Registers an attempt for the key.
   *
   * @throws ApiException with status 429 when the limit is already used up
   */
  public void consume(String key) {
    Instant now = clock.instant();
    Deque<Instant> history = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
    synchronized (history) {
      while (!history.isEmpty() && history.peekFirst().isBefore(now.minus(window))) {
        history.pollFirst();
      }
      if (history.size() >= maxAttempts) {
        throw ApiException.tooManyRequests("error.tooManyAttempts", window.toMinutes());
      }
      history.addLast(now);
    }
  }

  /** Forgets the attempts of a key, for example after a successful sign-in. */
  public void reset(String key) {
    attempts.remove(key);
  }
}
