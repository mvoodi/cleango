package com.cleango.auth.dto;

import jakarta.validation.constraints.NotNull;

/** Request to send a confirmation code again. */
public record ResendCodeRequest(@NotNull Long userId, @NotNull Channel channel) {

  /** Where to send the code. */
  public enum Channel { PHONE, EMAIL }
}
