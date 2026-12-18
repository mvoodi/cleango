package com.cleango.catalog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.Role;
import com.cleango.testing.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CatalogAdminIT extends IntegrationTest {

  @Test
  void adminManagesServicesAndOptions() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    Map<String, Object> service = Map.of("name", "Уборка офиса", "description", "Офисы",
        "workScope", List.of("Столы", "Полы"), "basePrice", 4000, "includedArea", 50,
        "pricePerSquareMeter", 40, "durationMinutes", 180, "sortOrder", 10);

    long serviceId = read(postAs(admin, "/api/admin/catalog/services", service)
        .andExpect(status().isCreated())).get("id").asLong();
    long optionId = read(postAs(admin, "/api/admin/catalog/services/{id}/options",
        Map.of("name", "Мытьё кухни", "price", 800, "extraMinutes", 40), serviceId)
        .andExpect(status().isCreated())).get("id").asLong();
    getAs(null, "/api/catalog/services/{id}", serviceId)
        .andExpect(jsonPath("$.options[0].name").value("Мытьё кухни"));

    putAs(admin, "/api/admin/catalog/options/{id}",
        Map.of("name", "Кухня целиком", "price", 900, "extraMinutes", 50), optionId)
        .andExpect(jsonPath("$.price").value(900));
    patchAs(admin, "/api/admin/catalog/options/{id}/active", Map.of("active", false), optionId)
        .andExpect(jsonPath("$.active").value(false));
    getAs(null, "/api/catalog/services/{id}", serviceId)
        .andExpect(jsonPath("$.options.length()").value(0));

    putAs(admin, "/api/admin/catalog/services/{id}", Map.of("name", "Уборка офиса",
        "description", "Офисы и коворкинги", "workScope", List.of("Столы"), "basePrice", 4500,
        "includedArea", 50, "pricePerSquareMeter", 40, "durationMinutes", 180, "sortOrder", 10),
        serviceId).andExpect(jsonPath("$.basePrice").value(4500));
    patchAs(admin, "/api/admin/catalog/services/{id}/active", Map.of("active", false), serviceId)
        .andExpect(jsonPath("$.active").value(false));
    getAs(null, "/api/catalog/services/{id}", serviceId).andExpect(status().isNotFound());
    getAs(admin, "/api/admin/catalog/services")
        .andExpect(jsonPath("$[?(@.id == %d)]", serviceId).exists());

    getAs(newUser(Role.CLIENT), "/api/admin/catalog/services").andExpect(status().isForbidden());
    postAs(admin, "/api/admin/catalog/services", Map.of("name", "")).andExpect(
        status().isBadRequest());
  }
}
