package com.cleango.auth.service;

import com.cleango.auth.domain.OtpCode;
import com.cleango.auth.domain.OtpCodeRepository;
import com.cleango.auth.domain.OtpPurpose;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Generates and checks one-time codes. */
@Service
public class OtpService {

  /** Wrong guesses allowed for one code before it stops working. */
  static final int MAX_ATTEMPTS_PER_CODE = 5;

  private final OtpCodeRepository codes;
  private final PasswordEncoder encoder;
  private final Clock clock;
  private final Duration ttl;
  private final int length;
  private final SecureRandom random = new SecureRandom();

  public OtpService(
      OtpCodeRepository codes,
      PasswordEncoder encoder,
      Clock clock,
      @Value("${cleango.otp.ttl}") Duration ttl,
      @Value("${cleango.otp.length}") int length) {
    this.codes = codes;
    this.encoder = encoder;
    this.clock = clock;
    this.ttl = ttl;
    this.length = length;
  }

  /** How long a new code stays valid. */
  public Duration ttl() {
    return ttl;
  }

  /** Creates a new code for the purpose, invalidating earlier ones, and returns it in clear. */
  @Transactional
  public String issue(long userId, OtpPurpose purpose) {
    codes.invalidateAll(userId, purpose);
    String code = randomDigits();
    codes.save(new OtpCode(userId, purpose, encoder.encode(code), clock.instant().plus(ttl)));
    return code;
  }

  /**
   * Checks a code. A wrong guess is saved even when the surrounding transaction rolls back, so
   * the attempt limit cannot be bypassed.
   *
   * @return true if the code is right; the code is then used up
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = RuntimeException.class)
  public boolean verify(long userId, OtpPurpose purpose, String code) {
    return codes.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(userId, purpose)
        .filter(otp -> otp.isUsableAt(clock.instant(), MAX_ATTEMPTS_PER_CODE))
        .map(otp -> check(otp, code))
        .orElse(false);
  }

  private boolean check(OtpCode otp, String code) {
    otp.registerAttempt();
    boolean matches = code != null && encoder.matches(code, otp.getCodeHash());
    if (matches) {
      otp.markUsed();
    }
    return matches;
  }

  private String randomDigits() {
    StringBuilder builder = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
      builder.append(random.nextInt(10));
    }
    return builder.toString();
  }
}
