package com.cleango.auth.service;

import com.cleango.auth.domain.OtpPurpose;
import com.cleango.auth.dto.ForgotPasswordRequest;
import com.cleango.auth.dto.LoginRequest;
import com.cleango.auth.dto.PhoneVerificationResponse;
import com.cleango.auth.dto.RegisterRequest;
import com.cleango.auth.dto.RegistrationResponse;
import com.cleango.auth.dto.ResendCodeRequest;
import com.cleango.auth.dto.ResetPasswordRequest;
import com.cleango.auth.dto.TokenResponse;
import com.cleango.auth.dto.VerificationResponse;
import com.cleango.auth.dto.VerifyContactsRequest;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.JwtService;
import com.cleango.common.security.RateLimiter;
import com.cleango.user.domain.UserStatus;
import com.cleango.user.dto.AccountState;
import com.cleango.user.service.AccountService;
import com.cleango.user.service.AccountService.NewAccount;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * Registration with phone and e-mail confirmation, sign-in, token refresh and password
 * recovery. Sign-in and code checks are rate limited against password and code guessing.
 */
@Service
public class AuthService {

  private final AccountService accounts;
  private final OtpService otpService;
  private final VerificationCodeSender codeSender;
  private final TelegramVerificationService telegram;
  private final JwtService jwtService;
  private final RateLimiter rateLimiter;
  private final Clock clock;

  public AuthService(AccountService accounts, OtpService otpService,
      VerificationCodeSender codeSender, TelegramVerificationService telegram,
      JwtService jwtService, RateLimiter rateLimiter, Clock clock) {
    this.accounts = accounts;
    this.otpService = otpService;
    this.codeSender = codeSender;
    this.telegram = telegram;
    this.jwtService = jwtService;
    this.rateLimiter = rateLimiter;
    this.clock = clock;
  }

  /** Creates a client account and starts the confirmation of its phone and e-mail. */
  public RegistrationResponse register(RegisterRequest request) {
    AccountState account = accounts.registerClient(new NewAccount(
        request.phone(), request.email(), request.password(), request.fullName()));
    sendPhoneCode(account);
    sendEmailCode(account);
    return new RegistrationResponse(account.id(), account.phone(), account.email(),
        otpService.ttl().toMinutes());
  }

  /** Tells how to confirm the phone; with the Telegram bot switched on, creates a link to it. */
  public PhoneVerificationResponse startPhoneVerification(long userId) {
    rateLimiter.consume("phone-verification:" + userId);
    AccountState account = accounts.getState(userId);
    if (!telegram.enabled()) {
      return new PhoneVerificationResponse(PhoneVerificationResponse.Method.SMS,
          account.phoneVerified(), account.emailVerified(), null, null);
    }
    TelegramVerificationService.Link link = account.phoneVerified()
        ? new TelegramVerificationService.Link(null, null) : telegram.createLink(userId);
    return new PhoneVerificationResponse(PhoneVerificationResponse.Method.TELEGRAM,
        account.phoneVerified(), account.emailVerified(), link.url(), link.token());
  }

  /** Sends a confirmation code again. */
  public void resendCode(ResendCodeRequest request) {
    rateLimiter.consume("otp-send:" + request.userId());
    AccountState account = accounts.getState(request.userId());
    if (request.channel() == ResendCodeRequest.Channel.PHONE && !account.phoneVerified()) {
      sendPhoneCode(account);
    } else if (request.channel() == ResendCodeRequest.Channel.EMAIL && !account.emailVerified()) {
      sendEmailCode(account);
    }
  }

  /**
   * Checks the codes. The user is signed in by the request whose correct code completes the
   * confirmation; a request without a code never gets tokens, because a user id is not a secret.
   */
  public VerificationResponse verifyContacts(VerifyContactsRequest request) {
    rateLimiter.consume("otp-check:" + request.userId());
    long userId = request.userId();
    AccountState account = accounts.getState(userId);
    boolean codeAccepted = false;
    if (!account.phoneVerified() && request.phoneCode() != null) {
      requireCode(userId, OtpPurpose.PHONE_VERIFICATION, request.phoneCode(),
          "auth.wrongPhoneCode");
      account = accounts.confirmPhone(userId);
      codeAccepted = true;
    }
    if (!account.emailVerified() && request.emailCode() != null) {
      requireCode(userId, OtpPurpose.EMAIL_VERIFICATION, request.emailCode(),
          "auth.wrongEmailCode");
      account = accounts.confirmEmail(userId);
      codeAccepted = true;
    }
    boolean signIn = codeAccepted && account.phoneVerified() && account.emailVerified();
    if (signIn) {
      ensureMaySignIn(account);
    }
    return new VerificationResponse(account.phoneVerified(), account.emailVerified(),
        signIn ? issueTokens(userId) : null);
  }

  /** Signs in by phone or e-mail and password. */
  public TokenResponse login(LoginRequest request) {
    String limitKey = "login:" + request.login().trim().toLowerCase();
    rateLimiter.consume(limitKey);
    AccountState account = accounts.checkCredentials(request.login(), request.password())
        .orElseThrow(() -> ApiException.unauthorized("auth.invalidCredentials"));
    ensureMaySignIn(account);
    rateLimiter.reset(limitKey);
    return issueTokens(account.id());
  }

  /** Exchanges a refresh token for a new token pair if the account may still sign in. */
  public TokenResponse refresh(String refreshToken) {
    long userId = jwtService.parseUserId(refreshToken, JwtService.TokenType.REFRESH)
        .orElseThrow(() -> ApiException.unauthorized("auth.invalidRefreshToken"));
    ensureMaySignIn(accounts.getState(userId));
    return issueTokens(userId);
  }

  /** Sends a recovery code if the e-mail belongs to an account; never reveals whether it does. */
  public void forgotPassword(ForgotPasswordRequest request) {
    rateLimiter.consume("reset-send:" + request.email().trim().toLowerCase());
    accounts.findByEmail(request.email()).ifPresent(account -> {
      String code = otpService.issue(account.id(), OtpPurpose.PASSWORD_RESET);
      codeSender.sendPasswordResetCode(account.email(), code, otpService.ttl().toMinutes());
    });
  }

  /** Sets a new password after checking the recovery code. */
  public void resetPassword(ResetPasswordRequest request) {
    rateLimiter.consume("reset-check:" + request.email().trim().toLowerCase());
    AccountState account = accounts.findByEmail(request.email())
        .orElseThrow(() -> ApiException.badRequest("auth.wrongResetCode"));
    requireCode(account.id(), OtpPurpose.PASSWORD_RESET, request.code(), "auth.wrongResetCode");
    accounts.changePassword(account.id(), request.newPassword());
  }

  private void ensureMaySignIn(AccountState account) {
    Instant now = clock.instant();
    boolean blocked = account.status() == UserStatus.BLOCKED
        && (account.blockedUntil() == null || account.blockedUntil().isAfter(now));
    if (blocked) {
      ApiException exception = ApiException.forbidden("auth.blocked", account.blockReason());
      exception.withProperty("blockReason", account.blockReason());
      if (account.blockedUntil() != null) {
        exception.withProperty("blockedUntil", account.blockedUntil());
      }
      throw exception;
    }
    if (account.status() == UserStatus.PENDING_VERIFICATION) {
      throw ApiException.forbidden("auth.notVerified")
          .withProperty("userId", account.id())
          .withProperty("phoneVerified", account.phoneVerified())
          .withProperty("emailVerified", account.emailVerified());
    }
  }

  private void requireCode(long userId, OtpPurpose purpose, String code, String errorKey) {
    if (!otpService.verify(userId, purpose, code)) {
      throw ApiException.badRequest(errorKey);
    }
  }

  private void sendPhoneCode(AccountState account) {
    if (telegram.enabled()) {
      return;
    }
    String code = otpService.issue(account.id(), OtpPurpose.PHONE_VERIFICATION);
    codeSender.sendPhoneCode(account.phone(), code, otpService.ttl().toMinutes());
  }

  private void sendEmailCode(AccountState account) {
    String code = otpService.issue(account.id(), OtpPurpose.EMAIL_VERIFICATION);
    codeSender.sendEmailCode(account.email(), code, otpService.ttl().toMinutes());
  }

  private TokenResponse issueTokens(long userId) {
    return new TokenResponse(jwtService.issueAccessToken(userId),
        jwtService.issueRefreshToken(userId), jwtService.accessTokenTtl().toSeconds());
  }
}
