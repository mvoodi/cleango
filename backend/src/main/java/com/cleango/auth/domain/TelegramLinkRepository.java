package com.cleango.auth.domain;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to links opened in the Telegram bot. */
public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {

  Optional<TelegramLink> findByToken(String token);

  Optional<TelegramLink> findByTokenAndExpiresAtAfter(String token, Instant moment);

  /** The registration a chat is confirming now: the link that was opened there last. */
  Optional<TelegramLink> findFirstByChatIdAndExpiresAtAfterOrderByIdDesc(
      Long chatId, Instant moment);

  /** A chat confirms one registration at a time, so opening a link forgets the earlier ones. */
  void deleteByChatIdAndIdNot(Long chatId, Long id);
}
