package com.cleango.auth.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Codes from the SMS and the e-mail. A contact that is already confirmed may be sent without a
 * code.
 */
public record VerifyContactsRequest(
    @NotNull Long userId,
    @Pattern(regexp = "\\d{6}") String phoneCode,
    @Pattern(regexp = "\\d{6}") String emailCode) {
}
