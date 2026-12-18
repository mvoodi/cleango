package com.cleango.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.Role;
import com.cleango.testing.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SupportAndAdminIT extends IntegrationTest {

  @Test
  void ticketConversationWithInternalNotesAndEscalation() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser client = newUser(Role.CLIENT);
    TestUser operator = newUser(Role.SUPPORT);
    TestUser cleaner = approvedCleaner(admin);
    long orderId = createOrder(client, orderForm(hoursFromNow(10), "ANY", null, null));
    postAs(cleaner, "/api/cleaner/orders/{id}/accept", null, orderId).andExpect(status().isOk());

    long ticketId = read(postAs(client, "/api/support/tickets", Map.of("subject", "Перенос",
        "orderId", orderId, "text", "Можно на час позже?"))
        .andExpect(status().isCreated())).get("summary").get("id").asLong();
    postAs(newUser(Role.CLIENT), "/api/support/tickets", Map.of("subject", "Чужой",
        "orderId", orderId, "text", "Текст")).andExpect(status().isForbidden());

    getAs(operator, "/api/support/desk/tickets?status=NEW")
        .andExpect(jsonPath("$.items[?(@.id == %d)]", ticketId).exists());
    postAs(operator, "/api/support/desk/tickets/{id}/take", null, ticketId)
        .andExpect(jsonPath("$.summary.status").value("IN_PROGRESS"));
    postAs(operator, "/api/support/desk/tickets/{id}/messages",
        Map.of("text", "Проверить график клинера", "internal", true), ticketId);
    postAs(operator, "/api/support/desk/tickets/{id}/participants", Map.of("side", "CLEANER"),
        ticketId).andExpect(jsonPath("$.participants.length()").value(2));
    postAs(operator, "/api/support/desk/tickets/{id}/messages",
        Map.of("text", "Уточняем у клинера", "internal", false), ticketId)
        .andExpect(jsonPath("$.summary.status").value("WAITING_USER"));

    JsonNode clientView = read(getAs(client, "/api/support/tickets/{id}", ticketId));
    assertThat(clientView.get("messages").findValuesAsText("text"))
        .contains("Уточняем у клинера").doesNotContain("Проверить график клинера");
    getAs(cleaner, "/api/support/tickets").andExpect(jsonPath("$.totalItems").value(1));
    postAs(cleaner, "/api/support/tickets/{id}/messages", Map.of("text", "Смогу в 11:00"),
        ticketId).andExpect(jsonPath("$.summary.status").value("IN_PROGRESS"));
    getAs(client, "/api/notifications").andExpect(
        jsonPath("$.items[?(@.type == 'SUPPORT')]").exists());
    getAs(newUser(Role.CLIENT), "/api/support/tickets/{id}", ticketId)
        .andExpect(status().isForbidden());

    postAs(operator, "/api/support/desk/tickets/{id}/escalate",
        Map.of("note", "Повторные жалобы"), ticketId)
        .andExpect(jsonPath("$.summary.escalated").value(true));
    getAs(admin, "/api/support/desk/tickets?escalated=true")
        .andExpect(jsonPath("$.items[?(@.id == %d)]", ticketId).exists());
    postAs(operator, "/api/support/desk/tickets/{id}/status", Map.of("status", "CLOSED"),
        ticketId).andExpect(jsonPath("$.summary.status").value("CLOSED"));
    postAs(operator, "/api/support/desk/tickets/{id}/take", null, ticketId)
        .andExpect(status().isConflict());

    long dialogId = read(postAs(operator, "/api/support/desk/dialogs", Map.of("orderId", orderId,
        "side", "CLIENT", "subject", "Отдельный вопрос", "text", "Здравствуйте!"))
        .andExpect(status().isCreated())).get("summary").get("id").asLong();
    getAs(operator, "/api/support/desk/tickets/{id}", dialogId)
        .andExpect(jsonPath("$.summary.status").value("WAITING_USER"));
    getAs(client, "/api/support/desk/tickets").andExpect(status().isForbidden());
  }

  @Test
  void blockedUserLosesAccessAndActiveOrdersGoToSupport() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser operator = newUser(Role.SUPPORT);
    TestUser client = newUser(Role.CLIENT);
    TestUser cleaner = approvedCleaner(admin);
    long orderId = createOrder(client, orderForm(hoursFromNow(15), "ANY", null, null));
    postAs(cleaner, "/api/cleaner/orders/{id}/accept", null, orderId);

    Map<String, Object> block = new HashMap<>();
    block.put("reason", "Опоздания");
    block.put("until", clock.instant().plus(Duration.ofDays(7)).toString());
    postAs(admin, "/api/admin/users/{id}/block", block, cleaner.id())
        .andExpect(jsonPath("$.status").value("BLOCKED"));

    getAs(cleaner, "/api/me").andExpect(status().isUnauthorized());
    postAs(null, "/api/auth/login", Map.of("login", cleaner.phone(), "password", PASSWORD))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.blockReason").value("Опоздания"));
    assertThat(mail.lettersTo(cleaner.email()))
        .anyMatch(letter -> letter.text().contains("Опоздания"));

    JsonNode queue = read(getAs(operator, "/api/support/desk/tickets?status=NEW&size=100"));
    long systemTicket = 0;
    for (JsonNode ticket : queue.get("items")) {
      if (ticket.path("orderId").asLong() == orderId) {
        systemTicket = ticket.get("id").asLong();
      }
    }
    assertThat(systemTicket).isPositive();
    getAs(operator, "/api/support/desk/tickets/{id}", systemTicket)
        .andExpect(jsonPath("$.messages[0].internal").value(true));

    postAs(admin, "/api/admin/users/{id}/block", Map.of("reason", "x"), admin.id())
        .andExpect(status().isConflict());
    postAs(admin, "/api/admin/users/{id}/unblock", null, cleaner.id())
        .andExpect(jsonPath("$.status").value("ACTIVE"));
    getAs(admin, "/api/admin/users?query={q}", cleaner.phone())
        .andExpect(jsonPath("$.items[0].id").value(cleaner.id()));
    getAs(admin, "/api/admin/users/{id}", cleaner.id()).andExpect(status().isOk());
    getAs(admin, "/api/admin/audit").andExpect(
        jsonPath("$.items[?(@.action == 'USER_BLOCKED')]").exists());
  }

  @Test
  void adminCreatesOperatorsAndSeesStatistics() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    String phone = uniquePhone();
    postAs(admin, "/api/admin/users/operators", Map.of("fullName", "Оператор",
        "phone", phone, "email", "op" + phone.substring(1) + "@test.local",
        "password", PASSWORD))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.roles[0]").value("SUPPORT"));
    postAs(null, "/api/auth/login", Map.of("login", phone, "password", PASSWORD))
        .andExpect(status().isOk());

    JsonNode stats = read(getAs(admin, "/api/admin/stats").andExpect(status().isOk()));
    assertThat(stats.get("newUsers").asLong()).isPositive();
    assertThat(stats.get("ordersByStatus").has("CREATED")).isTrue();
    getAs(newUser(Role.SUPPORT), "/api/admin/stats").andExpect(status().isForbidden());
  }
}
