package com.cleango.common.error;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Business error that is shown to the user. It carries a message key from
 * {@code messages.properties} instead of a hard-coded text, so all user-facing texts live in
 * resource files.
 */
@Getter
public class ApiException extends RuntimeException {

  private final HttpStatus status;
  private final String messageKey;
  private final transient Object[] arguments;
  private final transient Map<String, Object> properties = new LinkedHashMap<>();

  public ApiException(HttpStatus status, String messageKey, Object... arguments) {
    super(messageKey);
    this.status = status;
    this.messageKey = messageKey;
    this.arguments = arguments;
  }

  /** Adds a machine-readable field to the error response, for example the id of an account. */
  public ApiException withProperty(String name, Object value) {
    properties.put(name, value);
    return this;
  }

  public static ApiException badRequest(String messageKey, Object... arguments) {
    return new ApiException(HttpStatus.BAD_REQUEST, messageKey, arguments);
  }

  public static ApiException unauthorized(String messageKey, Object... arguments) {
    return new ApiException(HttpStatus.UNAUTHORIZED, messageKey, arguments);
  }

  public static ApiException forbidden(String messageKey, Object... arguments) {
    return new ApiException(HttpStatus.FORBIDDEN, messageKey, arguments);
  }

  public static ApiException notFound(String messageKey, Object... arguments) {
    return new ApiException(HttpStatus.NOT_FOUND, messageKey, arguments);
  }

  public static ApiException conflict(String messageKey, Object... arguments) {
    return new ApiException(HttpStatus.CONFLICT, messageKey, arguments);
  }

  public static ApiException tooManyRequests(String messageKey, Object... arguments) {
    return new ApiException(HttpStatus.TOO_MANY_REQUESTS, messageKey, arguments);
  }
}
