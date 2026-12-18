package com.cleango.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrderStatusTest {

  @ParameterizedTest
  @CsvSource({
      "CREATED, ACCEPTED", "CREATED, CANCELLED",
      "ACCEPTED, EN_ROUTE", "ACCEPTED, CREATED", "ACCEPTED, CANCELLED",
      "EN_ROUTE, IN_PROGRESS", "IN_PROGRESS, COMPLETED", "IN_PROGRESS, CANCELLED"})
  void allowsTransitionsOfTheStatusModel(OrderStatus from, OrderStatus to) {
    assertThat(from.canTransitionTo(to)).isTrue();
  }

  @ParameterizedTest
  @CsvSource({
      "CREATED, EN_ROUTE", "CREATED, COMPLETED", "ACCEPTED, COMPLETED",
      "EN_ROUTE, ACCEPTED", "COMPLETED, CANCELLED", "CANCELLED, CREATED", "COMPLETED, CREATED"})
  void forbidsSkippingOrGoingBack(OrderStatus from, OrderStatus to) {
    assertThat(from.canTransitionTo(to)).isFalse();
  }

  @Test
  void clientMayCancelOnlyBeforeTheCleanerLeaves() {
    assertThat(OrderStatus.CREATED.isCancellableByClient()).isTrue();
    assertThat(OrderStatus.ACCEPTED.isCancellableByClient()).isTrue();
    assertThat(OrderStatus.EN_ROUTE.isCancellableByClient()).isFalse();
    assertThat(OrderStatus.IN_PROGRESS.isCancellableByClient()).isFalse();
  }

  @Test
  void finishedStatusesAreNotActive() {
    assertThat(OrderStatus.COMPLETED.isActive()).isFalse();
    assertThat(OrderStatus.CANCELLED.isActive()).isFalse();
    assertThat(OrderStatus.IN_PROGRESS.isActive()).isTrue();
  }
}
