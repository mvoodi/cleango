package com.cleango.common.security;

import java.util.Set;

/** The signed-in user as seen by controllers through {@code @AuthenticationPrincipal}. */
public record AuthenticatedUser(Long id, Set<Role> roles) {

  public boolean hasRole(Role role) {
    return roles.contains(role);
  }
}
