package com.cleango.cleaner.service;

import com.cleango.catalog.service.CatalogService;
import com.cleango.cleaner.domain.CleanerProfile;
import com.cleango.cleaner.domain.CleanerProfileRepository;
import com.cleango.cleaner.domain.PersonalIdNumber;
import com.cleango.cleaner.dto.CleanerApplicationRequest;
import com.cleango.cleaner.dto.CleanerProfileResponse;
import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.error.ApiException;
import com.cleango.common.storage.FileCategory;
import com.cleango.common.storage.FileStorageService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A client's application to become an independent cleaner, and the cleaner's own profile. */
@Service
public class CleanerApplicationService {

  private static final int MINIMUM_AGE = 18;

  private final CleanerProfileRepository profiles;
  private final CatalogService catalogService;
  private final FileStorageService fileStorage;
  private final CleanerMapper mapper;
  private final Clock clock;

  public CleanerApplicationService(CleanerProfileRepository profiles,
      CatalogService catalogService, FileStorageService fileStorage, CleanerMapper mapper,
      Clock clock) {
    this.profiles = profiles;
    this.catalogService = catalogService;
    this.fileStorage = fileStorage;
    this.mapper = mapper;
    this.clock = clock;
  }

  /**
   * Submits the application, or resubmits it after a rejection. The PIN must contain the given
   * birth date and all photos must have been uploaded by the applicant.
   */
  @Transactional
  public CleanerProfileResponse submit(long userId, CleanerApplicationRequest request) {
    validate(userId, request);
    CleanerProfile.Application application = toApplication(request);
    Instant now = clock.instant();
    Optional<CleanerProfile> existing = profiles.findById(userId);
    if (existing.isEmpty()) {
      return mapper.toResponse(profiles.save(CleanerProfile.apply(userId, application, now)));
    }
    CleanerProfile profile = existing.get();
    VerificationStatus status = profile.getVerificationStatus();
    if (status == VerificationStatus.PENDING || status == VerificationStatus.APPROVED) {
      throw ApiException.conflict("cleaner.applicationAlreadySubmitted");
    }
    profile.submit(application, now);
    return mapper.toResponse(profile);
  }

  /** Returns the cleaner profile of the user, if there is one. */
  @Transactional(readOnly = true)
  public Optional<CleanerProfileResponse> findOwn(long userId) {
    return profiles.findById(userId).map(mapper::toResponse);
  }

  /** Switches "на линии": only cleaners allowed to work may go online. */
  @Transactional
  public CleanerProfileResponse setOnline(long userId, boolean online) {
    CleanerProfile profile = profiles.findById(userId)
        .orElseThrow(() -> ApiException.notFound("cleaner.notFound"));
    if (online && !profile.mayWork()) {
      throw ApiException.conflict("cleaner.notVerified");
    }
    profile.setOnline(online);
    return mapper.toResponse(profile);
  }

  private void validate(long userId, CleanerApplicationRequest request) {
    LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
    if (request.birthDate().plusYears(MINIMUM_AGE).isAfter(today)) {
      throw ApiException.badRequest("cleaner.tooYoung", MINIMUM_AGE);
    }
    if (!PersonalIdNumber.matchesBirthDate(request.personalIdNumber(), request.birthDate())) {
      throw ApiException.badRequest("cleaner.pinDoesNotMatchBirthDate");
    }
    catalogService.requireActiveServices(request.serviceTypeIds());
    fileStorage.requireOwnedFiles(userId, FileCategory.AVATAR, List.of(request.photoFileId()));
    fileStorage.requireOwnedFiles(userId, FileCategory.IDENTITY_DOCUMENT, List.of(
        request.idCardFrontFileId(), request.idCardBackFileId(), request.selfieFileId()));
  }

  private CleanerProfile.Application toApplication(CleanerApplicationRequest request) {
    return new CleanerProfile.Application(request.birthDate(), request.photoFileId(),
        request.district().trim(), request.serviceTypeIds(), request.experienceYears(),
        request.schedule().trim(), request.about(), request.personalIdNumber(),
        request.idCardFrontFileId(), request.idCardBackFileId(), request.selfieFileId());
  }
}
