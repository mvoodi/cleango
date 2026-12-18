package com.cleango.notification.web;

import com.cleango.common.security.AuthenticatedUser;
import java.security.Principal;

/** WebSocket session user; its name is the user id, used to address personal queues. */
public record StompPrincipal(AuthenticatedUser user) implements Principal {

  @Override
  public String getName() {
    return String.valueOf(user.id());
  }
}
