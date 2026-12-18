package com.cleango.demo;

import com.cleango.catalog.dto.ServiceTypeResponse;
import com.cleango.catalog.service.CatalogService;
import com.cleango.cleaner.dto.CleanerApplicationRequest;
import com.cleango.cleaner.service.CleanerApplicationService;
import com.cleango.cleaner.service.CleanerModerationService;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.Role;
import com.cleango.common.storage.FileCategory;
import com.cleango.common.storage.FileStorageService;
import com.cleango.company.domain.LegalForm;
import com.cleango.company.dto.CompanyApplicationRequest;
import com.cleango.company.dto.CompanyResponse;
import com.cleango.company.service.CompanyApplicationService;
import com.cleango.company.service.CompanyModerationService;
import com.cleango.company.service.CompanyStaffService;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.domain.PerformerChoice;
import com.cleango.order.dto.CreateOrderRequest;
import com.cleango.order.dto.OrderView;
import com.cleango.order.service.CleanerOrderService;
import com.cleango.order.service.CompanyOrderService;
import com.cleango.order.service.OrderService;
import com.cleango.rating.dto.RateRequest;
import com.cleango.rating.service.RatingService;
import com.cleango.support.dto.CreateTicketRequest;
import com.cleango.support.service.SupportService;
import com.cleango.user.service.AccountService;
import com.cleango.user.service.AccountService.NewAccount;
import com.cleango.user.service.UserService;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Fills an empty database with demo accounts for every role and orders in different statuses.
 * Everything goes through the same services that the API uses, so demo data obeys all rules:
 * applications are moderated, orders are accepted, completed and rated step by step.
 *
 * <p>All demo accounts share the password {@value #PASSWORD}. Turned off with
 * {@code DEMO_DATA=false}. Seeding runs in one transaction: it is either complete or absent.
 */
@Slf4j
@Component
@Order(2)
@ConditionalOnProperty(name = "cleango.demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

  static final String PASSWORD = "demo12345";
  private static final String CLIENT_PHONE = "+996700000001";
  private static final ZoneId BISHKEK = ZoneId.of("Asia/Bishkek");
  private static final Color PINE = new Color(0x1F5C4A);
  private static final Color APRICOT = new Color(0xF0A35E);

  private final AccountService accountService;
  private final UserService userService;
  private final FileStorageService files;
  private final CatalogService catalog;
  private final CleanerApplicationService cleanerApplications;
  private final CleanerModerationService cleanerModeration;
  private final CompanyApplicationService companyApplications;
  private final CompanyModerationService companyModeration;
  private final CompanyStaffService companyStaff;
  private final OrderService orders;
  private final CleanerOrderService cleanerOrders;
  private final CompanyOrderService companyOrders;
  private final RatingService ratings;
  private final SupportService support;
  private final TransactionTemplate transaction;
  private final Clock clock;

  @SuppressWarnings("checkstyle:ParameterNumber")
  public DemoDataSeeder(AccountService accountService, UserService userService,
      FileStorageService files, CatalogService catalog,
      CleanerApplicationService cleanerApplications, CleanerModerationService cleanerModeration,
      CompanyApplicationService companyApplications, CompanyModerationService companyModeration,
      CompanyStaffService companyStaff, OrderService orders, CleanerOrderService cleanerOrders,
      CompanyOrderService companyOrders, RatingService ratings, SupportService support,
      TransactionTemplate transaction, Clock clock) {
    this.accountService = accountService;
    this.userService = userService;
    this.files = files;
    this.catalog = catalog;
    this.cleanerApplications = cleanerApplications;
    this.cleanerModeration = cleanerModeration;
    this.companyApplications = companyApplications;
    this.companyModeration = companyModeration;
    this.companyStaff = companyStaff;
    this.orders = orders;
    this.cleanerOrders = cleanerOrders;
    this.companyOrders = companyOrders;
    this.ratings = ratings;
    this.support = support;
    this.transaction = transaction;
    this.clock = clock;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (userService.findByLogin(CLIENT_PHONE).isPresent()) {
      return;
    }
    try {
      transaction.executeWithoutResult(status -> seed());
      log.info("Demo data created; every demo account uses the password {}", PASSWORD);
    } catch (RuntimeException exception) {
      log.error("Could not create demo data", exception);
    }
  }

  private void seed() {
    long adminId = userService.findByLogin(System.getenv().getOrDefault("ADMIN_EMAIL",
        "admin@cleango.local")).orElseThrow().id();
    List<ServiceTypeResponse> services = catalog.listActive();
    ServiceTypeResponse regular = services.get(0);
    ServiceTypeResponse general = services.get(1);

    final long client = account("Айгуль Сыдыкова", CLIENT_PHONE, "client@cleango.local",
        Role.CLIENT);
    final long secondClient = account("Бакыт Осмонов", "+996700000002", "client2@cleango.local",
        Role.CLIENT);
    long cleaner = account("Нургуль Абдыкадырова", "+996700000003", "cleaner@cleango.local",
        Role.CLIENT);
    final long newcomer = account("Эрмек Токтогулов", "+996700000004", "newcomer@cleango.local",
        Role.CLIENT);
    final long owner = account("Азамат Бейшеналиев", "+996700000005", "company@cleango.local",
        Role.CLIENT);
    final long staffCleaner = account("Жылдыз Мамытова", "+996700000006", "staff@cleango.local",
        Role.CLIENT);
    account("Мария Ким", "+996700000007", "support@cleango.local", Role.SUPPORT);

    applyAsCleaner(cleaner, LocalDate.of(1995, 3, 14), "21403199500123", "Свердловский",
        Set.of(regular.id(), general.id()), 4);
    cleanerModeration.approve(adminId, cleaner);
    cleanerApplications.setOnline(cleaner, true);
    applyAsCleaner(newcomer, LocalDate.of(1998, 8, 5), "10508199800456", "Октябрьский",
        Set.of(regular.id()), 1);

    long companyId = registerCompany(owner);
    companyModeration.approve(adminId, companyId);
    long invitationId = companyStaff.invite(owner, "+996700000006").id();
    companyStaff.accept(staffCleaner, invitationId);

    AuthenticatedUser clientUser = new AuthenticatedUser(client, Set.of(Role.CLIENT));
    AuthenticatedUser secondUser = new AuthenticatedUser(secondClient, Set.of(Role.CLIENT));
    AuthenticatedUser cleanerUser =
        new AuthenticatedUser(cleaner, EnumSet.of(Role.CLIENT, Role.CLEANER));
    final AuthenticatedUser ownerUser =
        new AuthenticatedUser(owner, EnumSet.of(Role.CLIENT, Role.COMPANY_ADMIN));

    completeAndRate(clientUser, cleanerUser, regular, 5, "Всё блестит, спасибо!");
    completeAndRate(secondUser, cleanerUser, general, 4, "Хорошо, но немного опоздала.");

    OrderView accepted = orders.create(clientUser, order(general, tomorrowAt(10),
        PerformerChoice.ANY, null, null));
    cleanerOrders.accept(cleanerUser, accepted.id());
    orders.create(secondUser, order(regular, tomorrowAt(15), PerformerChoice.ANY, null, null));
    OrderView cancelled = orders.create(clientUser, order(regular, tomorrowAt(18),
        PerformerChoice.ANY, null, null));
    orders.cancelByClient(clientUser, cancelled.id(), "Планы изменились");

    OrderView companyOrder = orders.create(secondUser, order(general, tomorrowAt(11),
        PerformerChoice.COMPANY, null, companyId));
    companyOrders.assign(ownerUser, companyOrder.id(), staffCleaner);
    orders.create(clientUser, order(regular, tomorrowAt(16), PerformerChoice.COMPANY, null,
        companyId));

    support.create(client, new CreateTicketRequest("Можно перенести уборку на час позже?",
        accepted.id(), "Здравствуйте! Завтра не успеваю к 10:00, можно перенести на 11:00?"));
  }

  private long account(String name, String phone, String email, Role role) {
    return accountService.createStaff(new NewAccount(phone, email, PASSWORD, name), role).id();
  }

  private void applyAsCleaner(long userId, LocalDate birthDate, String pin, String district,
      Set<Long> serviceIds, int experience) {
    cleanerApplications.submit(userId, new CleanerApplicationRequest(birthDate,
        picture(userId, FileCategory.AVATAR, "photo.png"), district, serviceIds, experience,
        "Будни 9:00–18:00", "Аккуратная и пунктуальная, работаю со своими средствами.", pin,
        picture(userId, FileCategory.IDENTITY_DOCUMENT, "id-front.png"),
        picture(userId, FileCategory.IDENTITY_DOCUMENT, "id-back.png"),
        picture(userId, FileCategory.IDENTITY_DOCUMENT, "selfie.png")));
  }

  private long registerCompany(long ownerId) {
    CompanyResponse company = companyApplications.submit(ownerId, new CompanyApplicationRequest(
        LegalForm.LLC, "Чистый Бишкек", "01203201910045", "30215478", "123456-3301-ООО",
        "г. Бишкек, ул. Киевская, 95", "Бейшеналиев Азамат Бакытович", "Азамат Бейшеналиев",
        "+996700000005", "Бишкек, все районы", "КЛ-2024-0187", LocalDate.now(clock).plusYears(2),
        "ОАО «Оптима Банк»", "1090000123456789", "109018",
        picture(ownerId, FileCategory.COMPANY_DOCUMENT, "certificate.png"),
        picture(ownerId, FileCategory.COMPANY_DOCUMENT, "license.png")));
    return company.id();
  }

  /** An order two hours ahead goes through every status at once and both sides rate it. */
  private void completeAndRate(AuthenticatedUser client, AuthenticatedUser cleaner,
      ServiceTypeResponse service, int score, String review) {
    Instant soon = clock.instant().plus(Duration.ofHours(2));
    OrderView order = orders.create(client, order(service, soon, PerformerChoice.CLEANER,
        cleaner.id(), null));
    cleanerOrders.accept(cleaner, order.id());
    cleanerOrders.advance(cleaner, order.id(), OrderStatus.EN_ROUTE);
    cleanerOrders.advance(cleaner, order.id(), OrderStatus.IN_PROGRESS);
    cleanerOrders.advance(cleaner, order.id(), OrderStatus.COMPLETED);
    ratings.rate(client.id(), order.id(), new RateRequest(score, review));
    ratings.rate(cleaner.id(), order.id(), new RateRequest(5, "Вежливый клиент."));
  }

  private static CreateOrderRequest order(ServiceTypeResponse service, Instant at,
      PerformerChoice choice, Long cleanerId, Long companyId) {
    Set<Long> options = service.options().isEmpty()
        ? Set.of() : Set.of(service.options().get(0).id());
    return new CreateOrderRequest(service.id(), options, 55, "Свердловский",
        "ул. Токтогула, 125", "кв. 14", at, "Домофон 14, собака добрая.", choice, cleanerId,
        companyId);
  }

  private Instant tomorrowAt(int hour) {
    return LocalDate.now(clock.withZone(BISHKEK)).plusDays(1)
        .atTime(LocalTime.of(hour, 0)).atZone(BISHKEK).toInstant();
  }

  /** A simple generated picture: demo documents need some image behind them. */
  private UUID picture(long ownerId, FileCategory category, String name) {
    BufferedImage image = new BufferedImage(480, 320, BufferedImage.TYPE_INT_RGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    graphics.setColor(new Color(0xF7F5F0));
    graphics.fillRect(0, 0, 480, 320);
    graphics.setColor(PINE);
    graphics.fillRoundRect(40, 40, 400, 240, 24, 24);
    graphics.setColor(APRICOT);
    graphics.fillOval(330, 70, 60, 60);
    graphics.dispose();
    try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
      ImageIO.write(image, "png", output);
      return files.storeBytes(ownerId, category, name, "image/png", output.toByteArray())
          .getId();
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }
}
