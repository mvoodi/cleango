package com.cleango.common.error;

import com.cleango.common.web.RequestIdFilter;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every error into an RFC 9457 Problem Details response. Internal details never reach
 * the client: unexpected errors are logged with the request id and the client only gets that id.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String PROBLEM_TYPE_BASE = "https://cleango.local/problems/";

  private final MessageSource messages;

  public GlobalExceptionHandler(MessageSource messages) {
    this.messages = messages;
  }

  @ExceptionHandler(ApiException.class)
  public ProblemDetail handleApiException(ApiException exception) {
    ProblemDetail problem =
        problem(exception.getStatus(), exception.getMessageKey(), exception.getArguments());
    exception.getProperties().forEach(problem::setProperty);
    return problem;
  }

  /** Two users changed the same record at once, for example two cleaners took one order. */
  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException exception) {
    return problem(HttpStatus.CONFLICT, "error.concurrentModification");
  }

  @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
  public ProblemDetail handleAccessDenied(RuntimeException exception) {
    return problem(HttpStatus.FORBIDDEN, "error.forbidden");
  }

  @ExceptionHandler(Exception.class)
  public ProblemDetail handleUnexpected(Exception exception) {
    log.error("Unhandled error", exception);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      @NonNull MethodArgumentNotValidException exception,
      @NonNull HttpHeaders headers,
      @NonNull HttpStatusCode status,
      @NonNull WebRequest request) {
    ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "error.validation");
    Map<String, String> fieldErrors = new LinkedHashMap<>();
    for (FieldError error : exception.getBindingResult().getFieldErrors()) {
      fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
    }
    body.setProperty("fields", fieldErrors);
    return ResponseEntity.badRequest().body(body);
  }

  private ProblemDetail problem(HttpStatus status, String messageKey, Object... arguments) {
    ProblemDetail problem = ProblemDetail.forStatus(status);
    problem.setType(URI.create(PROBLEM_TYPE_BASE + messageKey));
    problem.setTitle(status.getReasonPhrase());
    problem.setDetail(messages.getMessage(
        messageKey, arguments, messageKey, LocaleContextHolder.getLocale()));
    problem.setProperty("code", messageKey);
    problem.setProperty("requestId", MDC.get(RequestIdFilter.MDC_KEY));
    return problem;
  }
}
