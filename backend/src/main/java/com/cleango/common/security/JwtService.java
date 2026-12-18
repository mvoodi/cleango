package com.cleango.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/** Issues and verifies signed access and refresh tokens. */
@Service
public class JwtService {

  private static final String TYPE_CLAIM = "typ";

  private final SecretKey key;
  private final SecurityProperties properties;
  private final Clock clock;

  public JwtService(SecurityProperties properties, Clock clock) {
    this.key = Keys.hmacShaKeyFor(properties.jwtSecret().getBytes(StandardCharsets.UTF_8));
    this.properties = properties;
    this.clock = clock;
  }

  /** Kind of token, so a refresh token cannot be used to call the API. */
  public enum TokenType { ACCESS, REFRESH }

  /** Creates a short-lived token for API calls. */
  public String issueAccessToken(long userId) {
    return issue(userId, TokenType.ACCESS, properties.accessTokenTtl());
  }

  /** Creates a long-lived token used only to obtain a new token pair. */
  public String issueRefreshToken(long userId) {
    return issue(userId, TokenType.REFRESH, properties.refreshTokenTtl());
  }

  public Duration accessTokenTtl() {
    return properties.accessTokenTtl();
  }

  /**
   * Returns the user id stored in a valid token of the expected type, or empty when the token
   * is malformed, expired, forged or of another type.
   */
  public Optional<Long> parseUserId(String token, TokenType expectedType) {
    try {
      Claims claims = Jwts.parser()
          .verifyWith(key)
          .clock(() -> Date.from(clock.instant()))
          .build()
          .parseSignedClaims(token)
          .getPayload();
      if (!expectedType.name().equals(claims.get(TYPE_CLAIM, String.class))) {
        return Optional.empty();
      }
      return Optional.of(Long.valueOf(claims.getSubject()));
    } catch (JwtException | IllegalArgumentException exception) {
      return Optional.empty();
    }
  }

  private String issue(long userId, TokenType type, Duration ttl) {
    Instant now = clock.instant();
    return Jwts.builder()
        .subject(Long.toString(userId))
        .claim(TYPE_CLAIM, type.name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(ttl)))
        .signWith(key)
        .compact();
  }
}
