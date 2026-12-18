package com.cleango.testing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.JwtService;
import com.cleango.common.security.Role;
import com.cleango.user.service.AccountService;
import com.cleango.user.service.AccountService.NewAccount;
import com.cleango.user.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Base of integration tests: the whole application on a PostgreSQL container, driven through
 * HTTP with MockMvc. All tests share one context and one database, so each test creates its
 * own users and never relies on rows of other tests.
 */
@SpringBootTest(properties = {
    "cleango.demo-data=false",
    "cleango.storage.upload-dir=target/test-uploads",
    // Tests move the clock forward by hours; tokens must outlive that.
    "cleango.security.access-token-ttl=30d"})
@AutoConfigureMockMvc
@Import(TestInfrastructure.class)
public abstract class IntegrationTest {

  protected static final String PASSWORD = "secret123";
  private static final AtomicInteger SEQUENCE = new AtomicInteger();
  private static final byte[] PNG = Base64.getDecoder().decode(
      "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

  @Autowired
  protected MockMvc mvc;
  @Autowired
  protected ObjectMapper json;
  @Autowired
  protected AccountService accountService;
  @Autowired
  protected UserService userService;
  @Autowired
  protected JwtService jwtService;
  @Autowired
  protected MutableClock clock;
  @Autowired
  protected RecordingSmsGateway sms;
  @Autowired
  protected RecordingMailGateway mail;

  /** A signed-in test user. */
  public record TestUser(long id, String phone, String email, String token) {
  }

  @BeforeEach
  void resetClock() {
    clock.reset();
  }

  /** Creates an active account with confirmed contacts and the given role. */
  protected TestUser newUser(Role role) {
    int number = SEQUENCE.incrementAndGet();
    String phone = String.format("+99655%07d", number);
    String email = "user" + number + "@test.local";
    long id = accountService.createStaff(
        new NewAccount(phone, email, PASSWORD, "Пользователь " + number), role).id();
    if (role != Role.CLIENT) {
      userService.grantRole(id, Role.CLIENT);
    }
    return new TestUser(id, phone, email, jwtService.issueAccessToken(id));
  }

  /** Uploads a tiny PNG of the given category and returns its id. */
  protected String upload(TestUser owner, String category) throws Exception {
    MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", PNG);
    return read(mvc.perform(auth(multipart("/api/files").file(file)
        .param("category", category), owner)).andExpect(status().isOk())).get("id").asText();
  }

  /** The cleaner questionnaire with freshly uploaded photos. */
  protected Map<String, Object> cleanerApplication(TestUser user, LocalDate birthDate,
      String pin) throws Exception {
    Map<String, Object> form = new HashMap<>();
    form.put("birthDate", birthDate.toString());
    form.put("photoFileId", upload(user, "AVATAR"));
    form.put("district", "Свердловский");
    form.put("serviceTypeIds", List.of(firstServiceId()));
    form.put("experienceYears", 3);
    form.put("schedule", "Будни");
    form.put("about", "Опыт работы в отелях");
    form.put("personalIdNumber", pin);
    form.put("idCardFrontFileId", upload(user, "IDENTITY_DOCUMENT"));
    form.put("idCardBackFileId", upload(user, "IDENTITY_DOCUMENT"));
    form.put("selfieFileId", upload(user, "IDENTITY_DOCUMENT"));
    return form;
  }

  /** An approved independent cleaner who is online. */
  protected TestUser approvedCleaner(TestUser admin) throws Exception {
    TestUser cleaner = newUser(Role.CLIENT);
    postAs(cleaner, "/api/cleaner/application",
        cleanerApplication(cleaner, LocalDate.of(1990, 1, 2), "10201199000001"))
        .andExpect(status().isOk());
    postAs(admin, "/api/admin/applications/cleaners/{id}/approve", null, cleaner.id())
        .andExpect(status().isOk());
    patchAs(cleaner, "/api/cleaner/online", Map.of("online", true)).andExpect(status().isOk());
    return cleaner;
  }

  protected long firstServiceId() throws Exception {
    return read(mvc.perform(get("/api/catalog/services"))).get(0).get("id").asLong();
  }

  /** An order form for the first catalog service at the given time. */
  protected Map<String, Object> orderForm(Instant at, String choice, Long cleanerId,
      Long companyId) throws Exception {
    Map<String, Object> form = new HashMap<>();
    form.put("serviceTypeId", firstServiceId());
    form.put("areaSquareMeters", 60);
    form.put("district", "Свердловский");
    form.put("street", "ул. Токтогула, 1");
    form.put("apartment", "12");
    form.put("scheduledAt", at.toString());
    form.put("performerChoice", choice);
    form.put("cleanerId", cleanerId);
    form.put("companyId", companyId);
    return form;
  }

  protected long createOrder(TestUser client, Map<String, Object> form) throws Exception {
    return read(postAs(client, "/api/orders", form).andExpect(status().isCreated()))
        .get("id").asLong();
  }

  protected Instant hoursFromNow(long hours) {
    return clock.instant().plus(Duration.ofHours(hours));
  }

  protected static String uniquePhone() {
    return String.format("+99677%07d", SEQUENCE.incrementAndGet());
  }

  protected ResultActions getAs(TestUser user, String url, Object... vars) throws Exception {
    return mvc.perform(auth(get(url, vars), user));
  }

  protected ResultActions postAs(TestUser user, String url, Object body, Object... vars)
      throws Exception {
    return mvc.perform(withBody(auth(post(url, vars), user), body));
  }

  protected ResultActions putAs(TestUser user, String url, Object body, Object... vars)
      throws Exception {
    return mvc.perform(withBody(auth(put(url, vars), user), body));
  }

  protected ResultActions patchAs(TestUser user, String url, Object body, Object... vars)
      throws Exception {
    return mvc.perform(withBody(auth(patch(url, vars), user), body));
  }

  protected ResultActions deleteAs(TestUser user, String url, Object... vars) throws Exception {
    return mvc.perform(auth(delete(url, vars), user));
  }

  protected JsonNode read(ResultActions result) throws Exception {
    return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
  }

  private MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder request,
      Object body) throws Exception {
    if (body == null) {
      return request;
    }
    return request.contentType(MediaType.APPLICATION_JSON)
        .content(body instanceof String text ? text : json.writeValueAsString(body));
  }

  private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request,
      TestUser user) {
    return user == null ? request : request.header("Authorization", "Bearer " + user.token());
  }
}
