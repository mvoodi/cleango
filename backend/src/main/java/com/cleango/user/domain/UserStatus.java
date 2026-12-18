package com.cleango.user.domain;

/** Lifecycle of an account. */
public enum UserStatus {
  /** Registered, but the phone or the e-mail is not confirmed yet. */
  PENDING_VERIFICATION,
  ACTIVE,
  BLOCKED
}
