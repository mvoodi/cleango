package com.cleango.company.service;

import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.error.ApiException;
import com.cleango.common.storage.FileCategory;
import com.cleango.common.storage.FileStorageService;
import com.cleango.common.text.PhoneNumbers;
import com.cleango.company.domain.Company;
import com.cleango.company.domain.CompanyRepository;
import com.cleango.company.dto.CompanyApplicationRequest;
import com.cleango.company.dto.CompanyContactsRequest;
import com.cleango.company.dto.CompanyResponse;
import com.cleango.user.service.UserService;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A client's application to register a cleaning company. */
@Service
public class CompanyApplicationService {

  private final CompanyRepository companies;
  private final FileStorageService fileStorage;
  private final UserService userService;
  private final CompanyMapper mapper;
  private final Clock clock;

  public CompanyApplicationService(CompanyRepository companies, FileStorageService fileStorage,
      UserService userService, CompanyMapper mapper, Clock clock) {
    this.companies = companies;
    this.fileStorage = fileStorage;
    this.userService = userService;
    this.mapper = mapper;
    this.clock = clock;
  }

  /**
   * Submits the application, or resubmits it after a rejection. The company gets status
   * "на проверке" and receives no orders until the main administrator approves it.
   */
  @Transactional
  public CompanyResponse submit(long userId, CompanyApplicationRequest request) {
    fileStorage.requireOwnedFiles(userId, FileCategory.COMPANY_DOCUMENT,
        List.of(request.registrationCertificateFileId(), request.licenseFileId()));
    Company.Details details = toDetails(request);
    Optional<Company> existing = companies.findByOwnerId(userId);
    Company company;
    if (existing.isEmpty()) {
      company = companies.save(Company.apply(userId, details, clock.instant()));
    } else {
      company = existing.get();
      if (company.getVerificationStatus() != VerificationStatus.REJECTED) {
        throw ApiException.conflict("company.applicationAlreadySubmitted");
      }
      company.submit(details, clock.instant());
    }
    return mapper.toResponse(company, userService.getSummary(userId));
  }

  /** Returns the company of the user, if the user applied for one. */
  @Transactional(readOnly = true)
  public Optional<CompanyResponse> findOwn(long userId) {
    return companies.findByOwnerId(userId)
        .map(company -> mapper.toResponse(company, userService.getSummary(userId)));
  }

  /** Updates the contacts of an approved company. Legal and bank details cannot be changed. */
  @Transactional
  public CompanyResponse updateContacts(long userId, CompanyContactsRequest request) {
    Company company = companies.findByOwnerId(userId)
        .filter(found -> found.getVerificationStatus() == VerificationStatus.APPROVED)
        .orElseThrow(() -> ApiException.notFound("company.notFound"));
    company.changeContacts(request.contactPerson().trim(), toPhone(request.contactPhone()),
        request.serviceArea().trim());
    return mapper.toResponse(company, userService.getSummary(userId));
  }

  private String toPhone(String value) {
    String phone = PhoneNumbers.normalize(value);
    if (!PhoneNumbers.isValid(phone)) {
      throw ApiException.badRequest("user.invalidPhone");
    }
    return phone;
  }

  private Company.Details toDetails(CompanyApplicationRequest request) {
    String phone = toPhone(request.contactPhone());
    return new Company.Details(request.legalForm(), request.name().trim(), request.inn(),
        request.okpo(), request.registrationNumber().trim(), request.legalAddress().trim(),
        request.directorName().trim(), request.contactPerson().trim(), phone,
        request.serviceArea().trim(), request.licenseNumber().trim(),
        request.licenseValidUntil(), request.bankName().trim(), request.bankAccount(),
        request.bankBik(), request.registrationCertificateFileId(), request.licenseFileId());
  }
}
