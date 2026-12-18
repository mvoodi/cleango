package com.cleango.common.domain;

/** Result of the manual check of a cleaner or a company by the main administrator. */
public enum VerificationStatus {
  /** No own application, for example a cleaner who works only inside a company. */
  NOT_SUBMITTED,
  PENDING,
  APPROVED,
  REJECTED
}
