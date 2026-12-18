package com.cleango.company.event;

/** A company invited a user to its staff. */
public record CompanyInvitationCreatedEvent(long invitationId, long userId, String companyName) {
}
