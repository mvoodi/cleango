package com.cleango.admin.service;

import com.cleango.common.security.Role;
import com.cleango.user.service.AccountService;
import com.cleango.user.service.AccountService.NewAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Creates the main administrator from configuration when the database has none. The account
 * cannot register through the site, so this is the only way to get it.
 */
@Slf4j
@Component
@Order(1)
public class AdminBootstrap implements ApplicationRunner {

  private final AccountService accountService;
  private final AdminProperties properties;

  public AdminBootstrap(AccountService accountService, AdminProperties properties) {
    this.accountService = accountService;
    this.properties = properties;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (accountService.adminExists()) {
      return;
    }
    accountService.createStaff(new NewAccount(properties.phone(), properties.email(),
        properties.password(), "Главный администратор"), Role.ADMIN);
    log.info("Main administrator {} created", properties.email());
  }
}
