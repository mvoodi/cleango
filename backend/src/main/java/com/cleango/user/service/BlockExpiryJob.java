package com.cleango.user.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Lifts temporary blocks when their time is over. */
@Slf4j
@Component
public class BlockExpiryJob {

  private final UserService userService;

  public BlockExpiryJob(UserService userService) {
    this.userService = userService;
  }

  /** Runs every minute. */
  @Scheduled(fixedDelayString = "PT1M")
  public void liftExpiredBlocks() {
    int lifted = userService.liftExpiredBlocks();
    if (lifted > 0) {
      log.info("Lifted {} expired blocks", lifted);
    }
  }
}
