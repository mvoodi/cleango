package com.cleango.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cleango.common.error.ApiException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTest {

  private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
  private static final Duration WINDOW = Duration.ofHours(3);
  private static final long CLIENT = 1L;
  private static final long CLEANER = 2L;

  @Test
  void newOrderIsCreatedAndInTheOpenFeed() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofDays(1)));

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    assertThat(order.isInOpenFeed()).isTrue();
    assertThat(order.getHistory()).hasSize(1);
  }

  @Test
  void acceptAssignsTheCleanerAndRecordsHistory() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofDays(1)));

    order.accept(CLEANER, null, CLEANER, NOW);

    assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
    assertThat(order.isAssignedTo(CLEANER)).isTrue();
    assertThat(order.isParticipant(CLIENT)).isTrue();
    assertThat(order.getHistory()).hasSize(2);
  }

  @Test
  void companyAcceptRetargetsTheOrderToTheCompany() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofDays(1)));

    order.accept(CLEANER, 10L, 99L, NOW);

    assertThat(order.getTargetType()).isEqualTo(PerformerChoice.COMPANY);
    assertThat(order.getTargetCompanyId()).isEqualTo(10L);
  }

  @Test
  void releasedIndependentOrderReturnsToTheFeed() {
    Order order = order(PerformerChoice.CLEANER, CLEANER, NOW.plus(Duration.ofDays(1)));
    order.accept(CLEANER, null, CLEANER, NOW);

    order.release(CLEANER, "болею", NOW);

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    assertThat(order.getCleanerId()).isNull();
    assertThat(order.isInOpenFeed()).isTrue();
  }

  @Test
  void declinedOfferGoesToTheOpenFeed() {
    Order order = order(PerformerChoice.CLEANER, CLEANER, NOW.plus(Duration.ofDays(1)));

    order.declineOffer();

    assertThat(order.isInOpenFeed()).isTrue();
  }

  @Test
  void cleanerCannotDepartEarlierThanTheWindow() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofHours(5)));
    order.accept(CLEANER, null, CLEANER, NOW);

    assertThatThrownBy(() -> order.startTrip(CLEANER, WINDOW, NOW))
        .isInstanceOf(ApiException.class);

    order.startTrip(CLEANER, WINDOW, NOW.plus(Duration.ofHours(2)));
    assertThat(order.getStatus()).isEqualTo(OrderStatus.EN_ROUTE);
  }

  @Test
  void fullLifecycleEndsCompleted() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofHours(1)));
    order.accept(CLEANER, null, CLEANER, NOW);
    order.startTrip(CLEANER, WINDOW, NOW);
    order.startCleaning(CLEANER, NOW);
    order.complete(CLEANER, NOW.plus(Duration.ofHours(3)));

    assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    assertThat(order.getCompletedAt()).isEqualTo(NOW.plus(Duration.ofHours(3)));
  }

  @Test
  void statusesCannotBeSkipped() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofHours(1)));

    assertThatThrownBy(() -> order.complete(CLEANER, NOW)).isInstanceOf(ApiException.class);
  }

  @Test
  void clientCannotCancelAfterTheCleanerLeft() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofHours(1)));
    order.accept(CLEANER, null, CLEANER, NOW);
    order.startTrip(CLEANER, WINDOW, NOW);

    assertThatThrownBy(() -> order.cancel(CancelledBy.CLIENT, CLIENT, "передумал", NOW))
        .isInstanceOf(ApiException.class);

    order.cancel(CancelledBy.SUPPORT, 50L, "конфликт", NOW);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    assertThat(order.getCancelledBy()).isEqualTo(CancelledBy.SUPPORT);
  }

  @Test
  void systemCancelsOnlyUnacceptedOrders() {
    Order order = order(PerformerChoice.ANY, null, NOW.plus(Duration.ofHours(1)));
    order.accept(CLEANER, null, CLEANER, NOW);

    assertThatThrownBy(() -> order.cancel(CancelledBy.SYSTEM, null, "auto", NOW))
        .isInstanceOf(ApiException.class);
  }

  static Order order(PerformerChoice target, Long targetCleaner, Instant scheduledAt) {
    BigDecimal price = new BigDecimal("2500.00");
    return Order.create("CG-1", new Order.Draft(CLIENT, 1L, "Поддерживающая уборка", 50,
        "Свердловский", "ул. Токтогула, 1", "5", scheduledAt, 180, null, price, BigDecimal.ZERO,
        BigDecimal.ZERO, price, List.of(), target, targetCleaner, null), NOW);
  }
}
