package com.cleango.user.service;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.PrincipalLoader;
import com.cleango.user.domain.UserRepository;
import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Supplies the security layer with the up-to-date roles of active accounts. */
@Service
public class UserPrincipalLoader implements PrincipalLoader {

  private final UserRepository users;
  private final Clock clock;

  public UserPrincipalLoader(UserRepository users, Clock clock) {
    this.users = users;
    this.clock = clock;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<AuthenticatedUser> loadActiveUser(long userId) {
    return users.findById(userId)
        .filter(user -> user.getDeletedAt() == null && user.isActiveAt(clock.instant()))
        .map(user -> new AuthenticatedUser(user.getId(), Set.copyOf(user.getRoles())));
  }
}
