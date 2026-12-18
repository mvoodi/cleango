package com.cleango.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.cleango.common.security.JwtService.TokenType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

  private static final String SECRET = "test-secret-test-secret-test-secret-test-secret-123";
  private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");

  private final SecurityProperties properties = new SecurityProperties(SECRET,
      Duration.ofMinutes(15), Duration.ofDays(30), List.of());

  @Test
  void issuedTokenCarriesTheUserId() {
    JwtService jwt = new JwtService(properties, Clock.fixed(NOW, ZoneOffset.UTC));

    assertThat(jwt.parseUserId(jwt.issueAccessToken(42), TokenType.ACCESS)).contains(42L);
  }

  @Test
  void refreshTokenIsNotAcceptedAsAccessToken() {
    JwtService jwt = new JwtService(properties, Clock.fixed(NOW, ZoneOffset.UTC));

    assertThat(jwt.parseUserId(jwt.issueRefreshToken(42), TokenType.ACCESS)).isEmpty();
    assertThat(jwt.parseUserId(jwt.issueRefreshToken(42), TokenType.REFRESH)).contains(42L);
  }

  @Test
  void expiredOrForgedTokensAreRejected() {
    String token = new JwtService(properties, Clock.fixed(NOW, ZoneOffset.UTC))
        .issueAccessToken(42);
    JwtService later = new JwtService(properties,
        Clock.fixed(NOW.plus(Duration.ofMinutes(16)), ZoneOffset.UTC));

    assertThat(later.parseUserId(token, TokenType.ACCESS)).isEmpty();
    assertThat(later.parseUserId("not-a-token", TokenType.ACCESS)).isEmpty();
  }
}
