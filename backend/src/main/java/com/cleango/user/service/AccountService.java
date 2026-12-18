package com.cleango.user.service;

import com.cleango.common.error.ApiException;
import com.cleango.common.security.Role;
import com.cleango.common.text.PhoneNumbers;
import com.cleango.user.domain.User;
import com.cleango.user.domain.UserRepository;
import com.cleango.user.dto.AccountState;
import java.time.Clock;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Credentials and contact confirmation. Password hashes never leave this class: the
 * authentication module only receives an {@link AccountState}.
 */
@Service
public class AccountService {

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final UserMapper mapper;
  private final Clock clock;

  public AccountService(UserRepository users, PasswordEncoder passwordEncoder,
      UserMapper mapper, Clock clock) {
    this.users = users;
    this.passwordEncoder = passwordEncoder;
    this.mapper = mapper;
    this.clock = clock;
  }

  /** Data of a new account. */
  public record NewAccount(String phone, String email, String password, String fullName) {
  }

  /** Creates a client account waiting for phone and e-mail confirmation. */
  @Transactional
  public AccountState registerClient(NewAccount account) {
    String phone = requireValidPhone(account.phone());
    String email = account.email().trim().toLowerCase();
    ensureContactsAreFree(phone, email);
    User user = User.registerClient(phone, email, passwordEncoder.encode(account.password()),
        account.fullName().trim(), clock.instant());
    return mapper.toAccountState(users.save(user));
  }

  /** Creates an active staff account such as a support operator. */
  @Transactional
  public AccountState createStaff(NewAccount account, Role role) {
    String phone = requireValidPhone(account.phone());
    String email = account.email().trim().toLowerCase();
    ensureContactsAreFree(phone, email);
    User user = User.createStaff(phone, email, passwordEncoder.encode(account.password()),
        account.fullName().trim(), role, clock.instant());
    return mapper.toAccountState(users.save(user));
  }

  /** Returns the account if the login exists and the password matches it. */
  @Transactional(readOnly = true)
  public Optional<AccountState> checkCredentials(String login, String rawPassword) {
    return users.findByLogin(UserService.normalizeLogin(login))
        .filter(user -> passwordEncoder.matches(rawPassword, user.getPasswordHash()))
        .map(mapper::toAccountState);
  }

  /** Returns the current state of an account. */
  @Transactional(readOnly = true)
  public AccountState getState(long userId) {
    return mapper.toAccountState(find(userId));
  }

  /** Finds an account by e-mail, for password recovery. */
  @Transactional(readOnly = true)
  public Optional<AccountState> findByEmail(String email) {
    return users.findByEmailAndDeletedAtIsNull(email.trim().toLowerCase())
        .map(mapper::toAccountState);
  }

  /** Marks the phone as confirmed. */
  @Transactional
  public AccountState confirmPhone(long userId) {
    User user = find(userId);
    user.confirmPhone();
    return mapper.toAccountState(user);
  }

  /** Marks the e-mail as confirmed. */
  @Transactional
  public AccountState confirmEmail(long userId) {
    User user = find(userId);
    user.confirmEmail();
    return mapper.toAccountState(user);
  }

  /** Sets a new password. */
  @Transactional
  public void changePassword(long userId, String rawPassword) {
    find(userId).changePassword(passwordEncoder.encode(rawPassword));
  }

  /** Whether at least one main administrator exists. */
  @Transactional(readOnly = true)
  public boolean adminExists() {
    return users.existsByRolesContaining(Role.ADMIN);
  }

  private String requireValidPhone(String rawPhone) {
    String phone = PhoneNumbers.normalize(rawPhone);
    if (!PhoneNumbers.isValid(phone)) {
      throw ApiException.badRequest("user.invalidPhone");
    }
    return phone;
  }

  private void ensureContactsAreFree(String phone, String email) {
    if (users.existsByPhone(phone)) {
      throw ApiException.conflict("user.phoneTaken");
    }
    if (users.existsByEmail(email)) {
      throw ApiException.conflict("user.emailTaken");
    }
  }

  private User find(long userId) {
    return users.findById(userId).orElseThrow(() -> ApiException.notFound("user.notFound"));
  }
}
