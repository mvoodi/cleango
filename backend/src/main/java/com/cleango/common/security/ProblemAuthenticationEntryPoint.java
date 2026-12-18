package com.cleango.common.security;

import com.cleango.common.web.RequestIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** Answers 401 in the same Problem Details format as every other error. */
@Component
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private static final String MESSAGE_KEY = "error.unauthorized";

  private final ObjectMapper objectMapper;
  private final MessageSource messages;

  public ProblemAuthenticationEntryPoint(ObjectMapper objectMapper, MessageSource messages) {
    this.objectMapper = objectMapper;
    this.messages = messages;
  }

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException exception) throws IOException {
    ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.UNAUTHORIZED);
    problem.setDetail(messages.getMessage(
        MESSAGE_KEY, null, MESSAGE_KEY, LocaleContextHolder.getLocale()));
    problem.setProperty("code", MESSAGE_KEY);
    problem.setProperty("requestId", MDC.get(RequestIdFilter.MDC_KEY));
    response.setStatus(HttpStatus.UNAUTHORIZED.value());
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(response.getOutputStream(), problem);
  }
}
