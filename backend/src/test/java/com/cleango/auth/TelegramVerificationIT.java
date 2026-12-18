package com.cleango.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.auth.telegram.TelegramBotName;
import com.cleango.testing.FakeTelegram;
import com.cleango.testing.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The whole bot against a local Telegram API: link, shared contact, confirmed phone. */
class TelegramVerificationIT extends IntegrationTest {

  private static final FakeTelegram TELEGRAM = new FakeTelegram();

  @Autowired
  private TelegramBotName botName;

  @DynamicPropertySource
  static void telegram(DynamicPropertyRegistry registry) {
    registry.add("cleango.telegram.bot-token", () -> "test-token");
    registry.add("cleango.telegram.api-url", TELEGRAM::url);
  }

  @BeforeEach
  void waitForBot() throws InterruptedException {
    for (int i = 0; i < 100 && botName.get().isEmpty(); i++) {
      Thread.sleep(100);
    }
  }

  @Test
  void ownContactWithSamePhoneConfirmsRegistration() throws Exception {
    String phone = uniquePhone();
    String email = "tg" + phone.substring(1) + "@test.local";
    long userId = register(phone, email);
    JsonNode link = startVerification(userId);
    assertThat(link.get("telegramUrl").asText()).startsWith("https://t.me/cleango_test_bot?start=");
    String token = link.get("telegramToken").asText();

    TELEGRAM.text(501, "/start " + token);
    JsonNode question = TELEGRAM.nextAnswer();
    assertThat(question.at("/reply_markup/keyboard/0/0/request_contact").asBoolean()).isTrue();
    assertThat(question.get("text").asText()).doesNotContain(phone);

    TELEGRAM.contact(501, 999, phone);
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("чужой контакт");
    TELEGRAM.contact(501, 501, "996555000001");
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("не совпадает");
    getAs(null, "/api/auth/telegram/{token}", token)
        .andExpect(jsonPath("$.phoneVerified").value(false));

    TELEGRAM.contact(501, 501, phone.substring(1));
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("Номер подтверждён");
    getAs(null, "/api/auth/telegram/{token}", token)
        .andExpect(jsonPath("$.phoneVerified").value(true));

    postAs(null, "/api/auth/verify", Map.of("userId", userId))
        .andExpect(jsonPath("$.tokens").doesNotExist());
    postAs(null, "/api/auth/verify",
        Map.of("userId", userId, "emailCode", mail.lastCodeFor(email)))
        .andExpect(jsonPath("$.tokens.accessToken").isNotEmpty());
    assertThat(startVerification(userId).hasNonNull("telegramUrl")).isFalse();
  }

  @Test
  void linkIsBoundToOneChatAndExpires() throws Exception {
    String phone = uniquePhone();
    long userId = register(phone, "tg" + phone.substring(1) + "@test.local");
    String token = startVerification(userId).get("telegramToken").asText();

    TELEGRAM.contact(601, 601, phone);
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("Ссылка устарела");
    TELEGRAM.text(601, "/start " + token);
    TELEGRAM.nextAnswer();
    TELEGRAM.text(602, "/start " + token);
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("Ссылка устарела");

    clock.advance(Duration.ofMinutes(16));
    TELEGRAM.contact(601, 601, phone);
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("Ссылка устарела");
    getAs(null, "/api/auth/telegram/{token}", token)
        .andExpect(jsonPath("$.expired").value(true))
        .andExpect(jsonPath("$.phoneVerified").value(false));
    getAs(null, "/api/auth/telegram/unknown").andExpect(status().isNotFound());
    TELEGRAM.text(601, "привет");
    assertThat(TELEGRAM.nextAnswer().get("text").asText()).contains("cleanGo");
  }

  private long register(String phone, String email) throws Exception {
    return read(postAs(null, "/api/auth/register", Map.of("fullName", "Айгуль", "phone", phone,
        "email", email, "password", PASSWORD, "personalDataConsent", true))
        .andExpect(status().isCreated())).get("userId").asLong();
  }

  private JsonNode startVerification(long userId) throws Exception {
    return read(postAs(null, "/api/auth/phone-verification", Map.of("userId", userId))
        .andExpect(status().isOk()).andExpect(jsonPath("$.method").value("TELEGRAM")));
  }
}
