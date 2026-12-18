package com.cleango.cleaner.event;

/** The main administrator approved or rejected a cleaner application. */
public record CleanerApplicationReviewedEvent(long userId, boolean approved, String reason) {
}
