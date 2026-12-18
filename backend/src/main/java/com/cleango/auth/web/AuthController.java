package com.cleango.auth.web;

import com.cleango.auth.dto.ForgotPasswordRequest;
import com.cleango.auth.dto.LoginRequest;
import com.cleango.auth.dto.PhoneVerificationRequest;
import com.cleango.auth.dto.PhoneVerificationResponse;
import com.cleango.auth.dto.RefreshRequest;
import com.cleango.auth.dto.RegisterRequest;
import com.cleango.auth.dto.RegistrationResponse;
import com.cleango.auth.dto.ResendCodeRequest;
import com.cleango.auth.dto.ResetPasswordRequest;
import com.cleango.auth.dto.TelegramLinkStatus;
import com.cleango.auth.dto.TokenResponse;
import com.cleango.auth.dto.VerificationResponse;
import com.cleango.auth.dto.VerifyContactsRequest;
import com.cleango.auth.service.AuthService;
import com.cleango.auth.service.TelegramVerificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registration, sign-in and password recovery. All endpoints are public. */
@Tag(name = "Аутентификация")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthService authService;
  private final TelegramVerificationService telegram;

  public AuthController(AuthService authService, TelegramVerificationService telegram) {
    this.authService = authService;
    this.telegram = telegram;
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public RegistrationResponse register(@Valid @RequestBody RegisterRequest request) {
    return authService.register(request);
  }

  @PostMapping("/verify")
  public VerificationResponse verify(@Valid @RequestBody VerifyContactsRequest request) {
    return authService.verifyContacts(request);
  }

  @PostMapping("/phone-verification")
  public PhoneVerificationResponse startPhoneVerification(
      @Valid @RequestBody PhoneVerificationRequest request) {
    return authService.startPhoneVerification(request.userId());
  }

  @GetMapping("/telegram/{token}")
  public TelegramLinkStatus telegramStatus(@PathVariable String token) {
    return telegram.status(token);
  }

  @PostMapping("/resend-code")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void resendCode(@Valid @RequestBody ResendCodeRequest request) {
    authService.resendCode(request);
  }

  @PostMapping("/login")
  public TokenResponse login(@Valid @RequestBody LoginRequest request) {
    return authService.login(request);
  }

  @PostMapping("/refresh")
  public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
    return authService.refresh(request.refreshToken());
  }

  @PostMapping("/password/forgot")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
    authService.forgotPassword(request);
  }

  @PostMapping("/password/reset")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
    authService.resetPassword(request);
  }
}
