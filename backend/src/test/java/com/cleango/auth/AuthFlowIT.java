package com.cleango.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.Role;
import com.cleango.testing.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuthFlowIT extends IntegrationTest {

  @Test
  void registrationNeedsBothCodesBeforeSignIn() throws Exception {
    String phone = uniquePhone();
    String email = "new" + phone.substring(1) + "@test.local";
    JsonNode registration = read(postAs(null, "/api/auth/register", Map.of(
        "fullName", "Айгуль", "phone", phone, "email", email, "password", PASSWORD,
        "personalDataConsent", true)).andExpect(status().isCreated()));
    long userId = registration.get("userId").asLong();

    postAs(null, "/api/auth/login", Map.of("login", phone, "password", PASSWORD))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.phoneVerified").value(false));

    postAs(null, "/api/auth/verify", Map.of("userId", userId, "phoneCode", "000000"))
        .andExpect(status().isBadRequest());

    JsonNode afterPhone = read(postAs(null, "/api/auth/verify",
        Map.of("userId", userId, "phoneCode", sms.lastCodeFor(phone)))
        .andExpect(status().isOk()));
    assertThat(afterPhone.get("phoneVerified").asBoolean()).isTrue();
    assertThat(afterPhone.hasNonNull("tokens")).isFalse();

    postAs(null, "/api/auth/resend-code", Map.of("userId", userId, "channel", "EMAIL"))
        .andExpect(status().isAccepted());
    JsonNode verified = read(postAs(null, "/api/auth/verify",
        Map.of("userId", userId, "emailCode", mail.lastCodeFor(email)))
        .andExpect(status().isOk()));
    assertThat(verified.get("tokens").get("accessToken").asText()).isNotBlank();

    JsonNode tokens = read(postAs(null, "/api/auth/login",
        Map.of("login", email, "password", PASSWORD)).andExpect(status().isOk()));
    TestUser user = new TestUser(userId, phone, email, tokens.get("accessToken").asText());
    getAs(user, "/api/me").andExpect(status().isOk())
        .andExpect(jsonPath("$.fullName").value("Айгуль"));

    postAs(null, "/api/auth/refresh",
        Map.of("refreshToken", tokens.get("refreshToken").asText()))
        .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());
    postAs(null, "/api/auth/refresh", Map.of("refreshToken", "broken"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void confirmedAccountGetsNoTokensWithoutCode() throws Exception {
    TestUser user = newUser(Role.CLIENT);
    postAs(null, "/api/auth/verify", Map.of("userId", user.id()))
        .andExpect(jsonPath("$.tokens").doesNotExist());
    postAs(null, "/api/auth/verify",
        Map.of("userId", user.id(), "phoneCode", "000000", "emailCode", "000000"))
        .andExpect(jsonPath("$.tokens").doesNotExist());
  }

  @Test
  void registrationValidatesConsentAndDuplicates() throws Exception {
    TestUser existing = newUser(Role.CLIENT);
    Map<String, Object> form = new HashMap<>(Map.of("fullName", "Бакыт",
        "phone", existing.phone(), "email", "other@test.local", "password", PASSWORD,
        "personalDataConsent", true));
    postAs(null, "/api/auth/register", form).andExpect(status().isConflict());

    form.put("phone", uniquePhone());
    form.put("personalDataConsent", false);
    postAs(null, "/api/auth/register", form).andExpect(status().isBadRequest());
  }

  @Test
  void wrongPasswordIsRejectedAndPasswordCanBeReset() throws Exception {
    TestUser user = newUser(Role.CLIENT);
    postAs(null, "/api/auth/login", Map.of("login", user.phone(), "password", "wrong-pass"))
        .andExpect(status().isUnauthorized());

    postAs(null, "/api/auth/password/forgot", Map.of("email", user.email()))
        .andExpect(status().isAccepted());
    postAs(null, "/api/auth/password/reset", Map.of("email", user.email(),
        "code", mail.lastCodeFor(user.email()), "newPassword", "brand-new-pass"))
        .andExpect(status().isNoContent());

    postAs(null, "/api/auth/login", Map.of("login", user.phone(), "password", PASSWORD))
        .andExpect(status().isUnauthorized());
    postAs(null, "/api/auth/login", Map.of("login", user.phone(), "password", "brand-new-pass"))
        .andExpect(status().isOk());
  }

  @Test
  void tooManyFailedSignInsAreLimited() throws Exception {
    TestUser user = newUser(Role.CLIENT);
    for (int i = 0; i < 5; i++) {
      postAs(null, "/api/auth/login", Map.of("login", user.email(), "password", "bad-pass"));
    }
    postAs(null, "/api/auth/login", Map.of("login", user.email(), "password", PASSWORD))
        .andExpect(status().isTooManyRequests());
  }

  @Test
  void profileAndAddressesBelongToTheUser() throws Exception {
    TestUser user = newUser(Role.CLIENT);
    TestUser stranger = newUser(Role.CLIENT);
    patchAs(user, "/api/me", Map.of("fullName", "Новое имя"))
        .andExpect(jsonPath("$.fullName").value("Новое имя"));

    long addressId = read(postAs(user, "/api/me/addresses", Map.of("label", "Дом",
        "district", "Ленинский", "street", "ул. Ахунбаева, 5", "apartment", "7"))
        .andExpect(status().isCreated())).get("id").asLong();
    putAs(user, "/api/me/addresses/{id}", Map.of("label", "Работа", "district", "Ленинский",
        "street", "ул. Ахунбаева, 6"), addressId).andExpect(jsonPath("$.label").value("Работа"));
    getAs(user, "/api/me/addresses").andExpect(jsonPath("$.length()").value(1));

    deleteAs(stranger, "/api/me/addresses/{id}", addressId).andExpect(status().isNotFound());
    deleteAs(user, "/api/me/addresses/{id}", addressId).andExpect(status().isNoContent());
    getAs(null, "/api/me").andExpect(status().isUnauthorized());
  }
}
