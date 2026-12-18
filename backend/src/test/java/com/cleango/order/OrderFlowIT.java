package com.cleango.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.Role;
import com.cleango.order.service.OrderAutoCancelJob;
import com.cleango.testing.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderFlowIT extends IntegrationTest {

  @Autowired
  private OrderAutoCancelJob autoCancelJob;

  private TestUser admin;
  private TestUser client;

  @BeforeEach
  void setUp() {
    admin = newUser(Role.ADMIN);
    client = newUser(Role.CLIENT);
  }

  @Test
  void orderGoesThroughAllStatusesAndBothSidesRate() throws Exception {
    TestUser cleaner = approvedCleaner(admin);
    JsonNode created = read(postAs(client, "/api/orders",
        orderForm(hoursFromNow(5), "ANY", null, null)).andExpect(status().isCreated()));
    long orderId = created.get("id").asLong();
    assertThat(created.get("status").asText()).isEqualTo("CREATED");
    assertThat(created.get("price").decimalValue()).isPositive();

    JsonNode feed = read(getAs(cleaner, "/api/cleaner/orders/feed").andExpect(status().isOk()));
    assertThat(feed.findValuesAsText("number")).contains(created.get("number").asText());

    postAs(cleaner, "/api/cleaner/orders/{id}/accept", null, orderId)
        .andExpect(jsonPath("$.status").value("ACCEPTED"));
    getAs(client, "/api/orders/{id}", orderId)
        .andExpect(jsonPath("$.cleaner.id").value(cleaner.id()))
        .andExpect(jsonPath("$.addressHidden").value(false));

    postAs(cleaner, "/api/cleaner/orders/{id}/status", Map.of("status", "EN_ROUTE"), orderId)
        .andExpect(status().isConflict());
    clock.advance(Duration.ofHours(3));
    postAs(cleaner, "/api/cleaner/orders/{id}/status", Map.of("status", "EN_ROUTE"), orderId)
        .andExpect(jsonPath("$.status").value("EN_ROUTE"));
    postAs(client, "/api/orders/{id}/cancel", Map.of("reason", "передумал"), orderId)
        .andExpect(status().isConflict());
    postAs(cleaner, "/api/cleaner/orders/{id}/status", Map.of("status", "COMPLETED"), orderId)
        .andExpect(status().isConflict());
    postAs(cleaner, "/api/cleaner/orders/{id}/status", Map.of("status", "IN_PROGRESS"), orderId)
        .andExpect(status().isOk());
    postAs(cleaner, "/api/cleaner/orders/{id}/status", Map.of("status", "COMPLETED"), orderId)
        .andExpect(jsonPath("$.status").value("COMPLETED"));

    postAs(client, "/api/orders/{id}/rating", Map.of("score", 5, "comment", "Отлично"), orderId)
        .andExpect(jsonPath("$.myScore").value(5));
    postAs(client, "/api/orders/{id}/rating", Map.of("score", 4), orderId)
        .andExpect(status().isConflict());
    postAs(cleaner, "/api/orders/{id}/rating", Map.of("score", 4), orderId)
        .andExpect(jsonPath("$.receivedScore").value(5));
    getAs(null, "/api/cleaners/public/{id}", cleaner.id())
        .andExpect(jsonPath("$.rating").value(5.0));
    getAs(null, "/api/cleaners/public/{id}/reviews", cleaner.id())
        .andExpect(jsonPath("$.items[0].comment").value("Отлично"));

    getAs(cleaner, "/api/cleaner/orders/history").andExpect(jsonPath("$.totalItems").value(1));
    getAs(cleaner, "/api/cleaner/orders/stats?from={f}&to={t}",
        clock.instant().minus(Duration.ofDays(1)), clock.instant().plus(Duration.ofDays(1)))
        .andExpect(jsonPath("$.completedOrders").value(1));
    getAs(client, "/api/orders?status=COMPLETED").andExpect(jsonPath("$.totalItems").value(1));

    JsonNode notifications = read(getAs(client, "/api/notifications"));
    assertThat(notifications.get("totalItems").asInt()).isGreaterThanOrEqualTo(4);
    long first = notifications.get("items").get(0).get("id").asLong();
    postAs(client, "/api/notifications/{id}/read", null, first).andExpect(status().isNoContent());
    postAs(client, "/api/notifications/read-all", null).andExpect(status().isNoContent());
    getAs(client, "/api/notifications/unread-count").andExpect(jsonPath("$.count").value(0));

    long repeated = read(postAs(client, "/api/orders/{id}/repeat",
        Map.of("scheduledAt", hoursFromNow(30).toString()), orderId)
        .andExpect(status().isCreated())).get("id").asLong();
    assertThat(repeated).isNotEqualTo(orderId);
  }

  @Test
  void onlyOneOfTwoCleanersGetsTheOrder() throws Exception {
    TestUser first = approvedCleaner(admin);
    TestUser second = approvedCleaner(admin);
    long orderId = createOrder(client, orderForm(hoursFromNow(6), "ANY", null, null));

    ExecutorService pool = Executors.newFixedThreadPool(2);
    List<Callable<Integer>> attempts = new ArrayList<>();
    for (TestUser cleaner : List.of(first, second)) {
      attempts.add(() -> postAs(cleaner, "/api/cleaner/orders/{id}/accept", null, orderId)
          .andReturn().getResponse().getStatus());
    }
    List<Integer> statuses = new ArrayList<>();
    for (Future<Integer> result : pool.invokeAll(attempts)) {
      statuses.add(result.get());
    }
    pool.shutdown();

    assertThat(statuses).containsExactlyInAnyOrder(200, 409);
  }

  @Test
  void personalOfferCanBeDeclinedAndAcceptedOrderRefused() throws Exception {
    TestUser chosen = approvedCleaner(admin);
    TestUser other = approvedCleaner(admin);
    long orderId = createOrder(client, orderForm(hoursFromNow(8), "CLEANER", chosen.id(), null));

    getAs(chosen, "/api/cleaner/orders/offers").andExpect(jsonPath("$.length()").value(1));
    getAs(other, "/api/cleaner/orders/feed").andExpect(
        jsonPath("$[?(@.id == %d)]", orderId).doesNotExist());
    postAs(other, "/api/cleaner/orders/{id}/accept", null, orderId)
        .andExpect(status().isConflict());

    postAs(chosen, "/api/cleaner/orders/{id}/decline-offer", null, orderId)
        .andExpect(status().isNoContent());
    postAs(other, "/api/cleaner/orders/{id}/accept", null, orderId).andExpect(status().isOk());
    getAs(other, "/api/cleaner/orders/active").andExpect(jsonPath("$.length()").value(1));
    postAs(other, "/api/cleaner/orders/{id}/refuse", Map.of("reason", "Заболела"), orderId)
        .andExpect(jsonPath("$.status").value("CREATED"));
  }

  @Test
  void validationAndOwnershipRules() throws Exception {
    TestUser cleaner = approvedCleaner(admin);
    TestUser stranger = newUser(Role.CLIENT);

    postAs(client, "/api/orders", orderForm(clock.instant().plus(Duration.ofMinutes(20)),
        "ANY", null, null)).andExpect(status().isBadRequest());
    postAs(client, "/api/orders", orderForm(hoursFromNow(24 * 40), "ANY", null, null))
        .andExpect(status().isBadRequest());

    long orderId = createOrder(client, orderForm(hoursFromNow(10), "ANY", null, null));
    getAs(stranger, "/api/orders/{id}", orderId).andExpect(status().isForbidden());
    postAs(client, "/api/cleaner/orders/{id}/accept", null, orderId)
        .andExpect(status().isForbidden());
    getAs(client, "/api/admin/stats").andExpect(status().isForbidden());
    getAs(null, "/api/orders").andExpect(status().isUnauthorized());

    getAs(cleaner, "/api/orders/{id}", orderId)
        .andExpect(jsonPath("$.addressHidden").value(true));
    postAs(client, "/api/orders/{id}/cancel", Map.of("reason", "Планы изменились"), orderId)
        .andExpect(jsonPath("$.status").value("CANCELLED"));
  }

  @Test
  void unclaimedOrdersAreCancelledBeforeTheStart() throws Exception {
    long orderId = createOrder(client, orderForm(hoursFromNow(2), "ANY", null, null));

    clock.advance(Duration.ofMinutes(95));
    autoCancelJob.cancelUnclaimedOrders();

    getAs(client, "/api/orders/{id}", orderId)
        .andExpect(jsonPath("$.status").value("CANCELLED"))
        .andExpect(jsonPath("$.cancelledBy").value("SYSTEM"));
  }

  @Test
  void supportFindsAnOrderByNumberAndCancelsIt() throws Exception {
    TestUser operator = newUser(Role.SUPPORT);
    JsonNode order = read(postAs(client, "/api/orders",
        orderForm(hoursFromNow(12), "ANY", null, null)));

    getAs(operator, "/api/support/orders/by-number/{n}", order.get("number").asText())
        .andExpect(jsonPath("$.id").value(order.get("id").asLong()));
    postAs(operator, "/api/support/orders/{id}/cancel", Map.of("reason", "Жалоба"),
        order.get("id").asLong())
        .andExpect(jsonPath("$.cancelledBy").value("SUPPORT"));
    getAs(client, "/api/support/orders/by-number/{n}", order.get("number").asText())
        .andExpect(status().isForbidden());
  }

  @Test
  void quoteMatchesTheOrderPrice() throws Exception {
    JsonNode quote = read(postAs(null, "/api/catalog/quote",
        Map.of("serviceTypeId", firstServiceId(), "areaSquareMeters", 60))
        .andExpect(status().isOk()));
    JsonNode order = read(postAs(client, "/api/orders",
        orderForm(hoursFromNow(9), "ANY", null, null)));

    assertThat(order.get("price").decimalValue())
        .isEqualByComparingTo(quote.get("total").decimalValue());
  }
}
