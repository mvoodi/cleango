package com.cleango.common.security;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Builds Spring Security authentication objects from our principal. */
public final class SecurityTokens {

  private SecurityTokens() {
  }

  /** Creates an authentication token carrying the user's role authorities. */
  public static UsernamePasswordAuthenticationToken of(AuthenticatedUser user) {
    return new UsernamePasswordAuthenticationToken(user, null, user.roles().stream()
        .map(role -> new SimpleGrantedAuthority(role.authority()))
        .toList());
  }
}
