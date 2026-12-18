package com.cleango.cleaner;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.Role;
import com.cleango.testing.IntegrationTest;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CleanerOnboardingIT extends IntegrationTest {

  @Test
  void applicationIsModeratedManuallyAndGrantsTheCleanerRole() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser user = newUser(Role.CLIENT);
    getAs(user, "/api/cleaner/profile").andExpect(status().isNotFound());

    postAs(user, "/api/cleaner/application",
        cleanerApplication(user, LocalDate.of(1995, 3, 14), "21403199500123"))
        .andExpect(jsonPath("$.verificationStatus").value("PENDING"));
    patchAs(user, "/api/cleaner/online", Map.of("online", true))
        .andExpect(status().isForbidden());
    getAs(user, "/api/cleaner/orders/feed").andExpect(status().isForbidden());

    getAs(admin, "/api/admin/applications/cleaners?status=PENDING")
        .andExpect(jsonPath("$.items[?(@.userId == %d)]", user.id()).exists());
    getAs(admin, "/api/admin/applications/cleaners/{id}", user.id())
        .andExpect(jsonPath("$.personalIdMatchesBirthDate").value(true));
    String selfie = read(getAs(admin, "/api/admin/applications/cleaners/{id}", user.id()))
        .get("selfieFileId").asText();
    getAs(admin, "/api/files/{id}", selfie).andExpect(status().isOk());
    getAs(newUser(Role.CLIENT), "/api/files/{id}", selfie).andExpect(status().isForbidden());

    postAs(admin, "/api/admin/applications/cleaners/{id}/approve", null, user.id())
        .andExpect(jsonPath("$.verificationStatus").value("APPROVED"));
    getAs(user, "/api/me").andExpect(jsonPath("$.roles[?(@ == 'CLEANER')]").exists());
    patchAs(user, "/api/cleaner/online", Map.of("online", true))
        .andExpect(jsonPath("$.online").value(true));
    getAs(null, "/api/cleaners/public").andExpect(
        jsonPath("$[?(@.id == %d)]", user.id()).exists());
  }

  @Test
  void pinMustMatchTheBirthDateAndApplicantMustBeAdult() throws Exception {
    TestUser user = newUser(Role.CLIENT);

    postAs(user, "/api/cleaner/application",
        cleanerApplication(user, LocalDate.of(1995, 3, 14), "21503199500123"))
        .andExpect(status().isBadRequest());
    LocalDate young = LocalDate.now().minusYears(16);
    String pin = "2" + String.format("%02d%02d%d", young.getDayOfMonth(), young.getMonthValue(),
        young.getYear()) + "00001";
    postAs(user, "/api/cleaner/application", cleanerApplication(user, young, pin))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectedApplicantSeesTheReasonAndMayApplyAgain() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser user = newUser(Role.CLIENT);
    postAs(user, "/api/cleaner/application",
        cleanerApplication(user, LocalDate.of(1990, 5, 1), "10105199000002"))
        .andExpect(status().isOk());

    postAs(admin, "/api/admin/applications/cleaners/{id}/reject",
        Map.of("reason", "Фото паспорта нечитаемо"), user.id())
        .andExpect(jsonPath("$.verificationStatus").value("REJECTED"));
    postAs(admin, "/api/admin/applications/cleaners/{id}/approve", null, user.id())
        .andExpect(status().isConflict());
    getAs(user, "/api/cleaner/profile")
        .andExpect(jsonPath("$.rejectReason").value("Фото паспорта нечитаемо"));

    postAs(user, "/api/cleaner/application",
        cleanerApplication(user, LocalDate.of(1990, 5, 1), "10105199000002"))
        .andExpect(jsonPath("$.verificationStatus").value("PENDING"));
  }
}
