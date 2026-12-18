package com.cleango.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates a request by its {@code Authorization: Bearer} access token. Created by
 * {@link SecurityConfig} only, so the servlet container does not register it a second time.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtService jwtService;
  private final PrincipalLoader principalLoader;

  public JwtAuthenticationFilter(JwtService jwtService, PrincipalLoader principalLoader) {
    this.jwtService = jwtService;
    this.principalLoader = principalLoader;
  }

  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain chain) throws ServletException, IOException {
    extractToken(request)
        .flatMap(token -> jwtService.parseUserId(token, JwtService.TokenType.ACCESS))
        .flatMap(principalLoader::loadActiveUser)
        .ifPresent(user -> SecurityContextHolder.getContext()
            .setAuthentication(SecurityTokens.of(user)));
    chain.doFilter(request, response);
  }

  private Optional<String> extractToken(HttpServletRequest request) {
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (header == null || !header.startsWith(BEARER_PREFIX)) {
      return Optional.empty();
    }
    return Optional.of(header.substring(BEARER_PREFIX.length()));
  }
}
