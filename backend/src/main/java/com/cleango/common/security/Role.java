package com.cleango.common.security;

/** Roles of the role-based access model (appendix A of the specification). */
public enum Role {
  CLIENT,
  CLEANER,
  COMPANY_ADMIN,
  SUPPORT,
  ADMIN;

  /** Spring Security authority name, for example {@code ROLE_CLIENT}. */
  public String authority() {
    return "ROLE_" + name();
  }
}
