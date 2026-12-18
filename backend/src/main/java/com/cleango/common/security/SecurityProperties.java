package com.cleango.common.security;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Security settings from {@code cleango.security.*}. */
@ConfigurationProperties(prefix = "cleango.security")
public record SecurityProperties(
    String jwtSecret,
    Duration accessTokenTtl,
    Duration refreshTokenTtl,
    List<String> allowedOrigins) {
}
