package com.cleango.auth.service;

import com.cleango.auth.domain.TelegramLink;
import com.cleango.auth.domain.TelegramLinkRepository;
import com.cleango.auth.dto.TelegramLinkStatus;
import com.cleango.auth.telegram.TelegramBotName;
import com.cleango.auth.telegram.TelegramProperties;
import com.cleango.common.error.ApiException;
import com.cleango.common.text.PhoneNumbers;
import com.cleango.user.dto.AccountState;
import com.cleango.user.service.AccountService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confirms phone numbers through the Telegram bot for free. The user opens a one-time link and
 * shares the own contact; Telegram has already checked that number, so it only has to be equal
 * to the one given at registration.
 */
@Service
public class TelegramVerificationService {

  private static final int TOKEN_BYTES = 32;

  private final TelegramLinkRepository links;
  private final AccountService accounts;
  private final TelegramProperties properties;
  private final TelegramBotName botName;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  public TelegramVerificationService(TelegramLinkRepository links, AccountService accounts,
      TelegramProperties properties, TelegramBotName botName, Clock clock) {
    this.links = links;
    this.accounts = accounts;
    this.properties = properties;
    this.botName = botName;
    this.clock = clock;
  }

  /** What came of a shared contact. */
  public enum ContactResult { CONFIRMED, WRONG_PHONE, FOREIGN_CONTACT, NO_LINK }

  /** A link to the bot and the token to follow its result. */
  public record Link(String url, String token) {
  }

  /** Whether phones are confirmed in Telegram instead of by SMS. */
  public boolean enabled() {
    return properties.enabled();
  }

  /** Creates a link for an account whose phone is not confirmed yet. */
  @Transactional
  public Link createLink(long userId) {
    String username = botName.get()
        .orElseThrow(() -> ApiException.conflict("auth.telegramUnavailable"));
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    links.save(new TelegramLink(userId, token, clock.instant().plus(properties.linkTtl())));
    return new Link("https://t.me/" + username + "?start=" + token, token);
  }

  /** Tells the registration page whether the phone was confirmed in the bot. */
  @Transactional(readOnly = true)
  public TelegramLinkStatus status(String token) {
    TelegramLink link = links.findByToken(token)
        .orElseThrow(() -> ApiException.notFound("auth.telegramLinkNotFound"));
    return new TelegramLinkStatus(accounts.getState(link.getUserId()).phoneVerified(),
        !link.getExpiresAt().isAfter(clock.instant()));
  }

  /**
   * Opens a link in a chat.
   *
   * @return the masked phone to confirm, or empty if the link is wrong, old or not needed
   */
  @Transactional
  public Optional<String> open(String token, long chatId) {
    Optional<TelegramLink> found = links.findByTokenAndExpiresAtAfter(token, clock.instant())
        .filter(link -> link.getChatId() == null || link.getChatId() == chatId)
        .filter(link -> !accounts.getState(link.getUserId()).phoneVerified());
    found.ifPresent(link -> {
      link.openIn(chatId);
      links.deleteByChatIdAndIdNot(chatId, link.getId());
    });
    return found.map(link -> PhoneNumbers.mask(accounts.getState(link.getUserId()).phone()));
  }

  /** Compares the user's own number in Telegram with the number given at registration. */
  @Transactional
  public ContactResult confirmContact(long chatId, String telegramPhone) {
    Instant now = clock.instant();
    Optional<TelegramLink> link =
        links.findFirstByChatIdAndExpiresAtAfterOrderByIdDesc(chatId, now);
    if (link.isEmpty()) {
      return ContactResult.NO_LINK;
    }
    AccountState account = accounts.getState(link.get().getUserId());
    if (!digits(account.phone()).equals(digits(telegramPhone))) {
      return ContactResult.WRONG_PHONE;
    }
    accounts.confirmPhone(account.id());
    return ContactResult.CONFIRMED;
  }

  /** Telegram sends numbers with or without the leading plus. */
  private static String digits(String phone) {
    return phone == null ? "" : phone.replaceAll("\\D", "");
  }
}
