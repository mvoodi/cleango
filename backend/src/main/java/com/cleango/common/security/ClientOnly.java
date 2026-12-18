package com.cleango.common.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Allows an endpoint to personal accounts: clients, including those who also work as cleaners.
 * A company account keeps the CLIENT role it was registered with, but it neither orders cleaning
 * nor applies to become a cleaner.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasRole('CLIENT') and !hasRole('COMPANY_ADMIN')")
public @interface ClientOnly {
}
