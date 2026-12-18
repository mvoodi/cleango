package com.cleango.company.service;

import com.cleango.common.audit.AuditAction;
import com.cleango.common.audit.AuditService;
import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.error.ApiException;
import com.cleango.common.security.Role;
import com.cleango.common.web.PageResponse;
import com.cleango.company.domain.Company;
import com.cleango.company.domain.CompanyRepository;
import com.cleango.company.dto.CompanyResponse;
import com.cleango.company.event.CompanyApplicationReviewedEvent;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.time.Clock;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manual check of companies by the main administrator, and blocking of companies. */
@Service
public class CompanyModerationService {

  private static final String TARGET = "COMPANY";

  private final CompanyRepository companies;
  private final UserService userService;
  private final CompanyMapper mapper;
  private final AuditService audit;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public CompanyModerationService(CompanyRepository companies, UserService userService,
      CompanyMapper mapper, AuditService audit, ApplicationEventPublisher events, Clock clock) {
    this.companies = companies;
    this.userService = userService;
    this.mapper = mapper;
    this.audit = audit;
    this.events = events;
    this.clock = clock;
  }

  /** Lists companies in the given state, oldest application first. */
  @Transactional(readOnly = true)
  public PageResponse<CompanyResponse> list(VerificationStatus status, int page, int size) {
    Page<Company> result = companies.findByVerificationStatusOrderBySubmittedAtAsc(
        status, PageRequest.of(page, size));
    Map<Long, UserSummary> owners = userService.getSummaries(
        result.getContent().stream().map(Company::getOwnerId).toList());
    return PageResponse.of(result,
        company -> mapper.toResponse(company, owners.get(company.getOwnerId())));
  }

  /** Returns one company with links to its documents. */
  @Transactional(readOnly = true)
  public CompanyResponse get(long companyId) {
    return toResponse(find(companyId));
  }

  /** Approves the company: its owner becomes the company administrator. */
  @Transactional
  public CompanyResponse approve(long adminId, long companyId) {
    Company company = findPending(companyId);
    company.approve(adminId, clock.instant());
    userService.grantRole(company.getOwnerId(), Role.COMPANY_ADMIN);
    audit.record(adminId, AuditAction.COMPANY_APPROVED, TARGET, companyId, company.getName());
    events.publishEvent(new CompanyApplicationReviewedEvent(
        company.getOwnerId(), company.getName(), true, null));
    return toResponse(company);
  }

  /** Rejects the company with a reason; the owner may fix the data and apply again. */
  @Transactional
  public CompanyResponse reject(long adminId, long companyId, String reason) {
    Company company = findPending(companyId);
    company.reject(adminId, reason, clock.instant());
    audit.record(adminId, AuditAction.COMPANY_REJECTED, TARGET, companyId, reason);
    events.publishEvent(new CompanyApplicationReviewedEvent(
        company.getOwnerId(), company.getName(), false, reason));
    return toResponse(company);
  }

  /** Blocks a company: it stops receiving orders. */
  @Transactional
  public CompanyResponse block(long adminId, long companyId, String reason) {
    Company company = find(companyId);
    company.block(reason);
    audit.record(adminId, AuditAction.COMPANY_BLOCKED, TARGET, companyId, reason);
    return toResponse(company);
  }

  /** Lifts the block of a company. */
  @Transactional
  public CompanyResponse unblock(long adminId, long companyId) {
    Company company = find(companyId);
    company.unblock();
    audit.record(adminId, AuditAction.COMPANY_UNBLOCKED, TARGET, companyId, null);
    return toResponse(company);
  }

  /** Counts applications waiting for review. */
  @Transactional(readOnly = true)
  public long countPending() {
    return companies.countByVerificationStatus(VerificationStatus.PENDING);
  }

  private Company findPending(long companyId) {
    Company company = find(companyId);
    if (company.getVerificationStatus() != VerificationStatus.PENDING) {
      throw ApiException.conflict("moderation.notPending");
    }
    return company;
  }

  private Company find(long companyId) {
    return companies.findById(companyId)
        .orElseThrow(() -> ApiException.notFound("company.notFound"));
  }

  private CompanyResponse toResponse(Company company) {
    return mapper.toResponse(company, userService.getSummary(company.getOwnerId()));
  }
}
