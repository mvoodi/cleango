package com.cleango.order.dto;

import jakarta.validation.constraints.NotNull;

/** A company assigns one of its cleaners to an order. */
public record AssignCleanerRequest(@NotNull Long cleanerId) {
}
