package com.cleango.notification.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.JwtService;
import com.cleango.common.security.PrincipalLoader;
import com.cleango.common.security.Role;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * Authenticates the WebSocket connection with the same access token as REST calls, sent in the
 * STOMP CONNECT frame, and allows the shared order feed only to cleaners and companies.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

  static final String FEED_TOPIC = "/topic/feed";
  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtService jwtService;
  private final PrincipalLoader principalLoader;

  public StompAuthInterceptor(JwtService jwtService, PrincipalLoader principalLoader) {
    this.jwtService = jwtService;
    this.principalLoader = principalLoader;
  }

  @Override
  public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
    StompHeaderAccessor accessor =
        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
    if (accessor == null) {
      return message;
    }
    if (StompCommand.CONNECT.equals(accessor.getCommand())) {
      accessor.setUser(new StompPrincipal(authenticate(accessor)));
    } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
      checkSubscription(accessor);
    }
    return message;
  }

  private AuthenticatedUser authenticate(StompHeaderAccessor accessor) {
    String header = accessor.getFirstNativeHeader("Authorization");
    if (header == null || !header.startsWith(BEARER_PREFIX)) {
      throw new MessageDeliveryException("Missing access token");
    }
    return jwtService.parseUserId(header.substring(BEARER_PREFIX.length()),
            JwtService.TokenType.ACCESS)
        .flatMap(principalLoader::loadActiveUser)
        .orElseThrow(() -> new MessageDeliveryException("Invalid access token"));
  }

  private void checkSubscription(StompHeaderAccessor accessor) {
    if (!(accessor.getUser() instanceof StompPrincipal principal)) {
      throw new MessageDeliveryException("Not authenticated");
    }
    String destination = accessor.getDestination();
    boolean feed = FEED_TOPIC.equals(destination);
    boolean personal = destination != null && destination.startsWith("/user/queue/");
    if (!feed && !personal) {
      throw new MessageDeliveryException("Unknown destination");
    }
    AuthenticatedUser user = principal.user();
    if (feed && !user.hasRole(Role.CLEANER) && !user.hasRole(Role.COMPANY_ADMIN)) {
      throw new MessageDeliveryException("Feed is only for cleaners and companies");
    }
  }
}
