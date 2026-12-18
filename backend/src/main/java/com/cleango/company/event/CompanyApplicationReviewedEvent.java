package com.cleango.company.event;

/** The main administrator approved or rejected a company application. */
public record CompanyApplicationReviewedEvent(
    long ownerId, String companyName, boolean approved, String reason) {
}
