package com.cleango.company.service;

import com.cleango.cleaner.dto.StaffMember;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.error.ApiException;
import com.cleango.company.domain.Company;
import com.cleango.company.domain.CompanyRepository;
import com.cleango.company.dto.CompanyInfo;
import com.cleango.company.dto.PublicCompanyResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Company operations used by the order module and the public company list. */
@Service
public class CompanyService {

  private static final int RATING_SCALE = 2;

  private final CompanyRepository companies;
  private final CleanerService cleanerService;

  public CompanyService(CompanyRepository companies, CleanerService cleanerService) {
    this.companies = companies;
    this.cleanerService = cleanerService;
  }

  /**
   * Returns the id of the company administered by the user.
   *
   * @throws ApiException if the user has no approved, unblocked company
   */
  @Transactional(readOnly = true)
  public long requireOperationalCompanyOf(long adminUserId) {
    return findOperationalCompanyOf(adminUserId)
        .orElseThrow(() -> ApiException.forbidden("company.notOperational"));
  }

  /** Returns the id of the user's company if it is approved and not blocked. */
  @Transactional(readOnly = true)
  public Optional<Long> findOperationalCompanyOf(long adminUserId) {
    return companies.findByOwnerId(adminUserId)
        .filter(Company::isOperational)
        .map(Company::getId);
  }

  /** Returns basic data of a company. */
  @Transactional(readOnly = true)
  public Optional<CompanyInfo> findInfo(long companyId) {
    return companies.findById(companyId).map(company -> new CompanyInfo(company.getId(),
        company.getName(), company.getOwnerId(), company.isOperational()));
  }

  /** Lists approved companies with the rating of their staff. */
  @Transactional(readOnly = true)
  public List<PublicCompanyResponse> listPublic() {
    return companies.findByVerificationStatusAndBlockedFalseOrderByNameAsc(
            VerificationStatus.APPROVED).stream()
        .map(this::toPublic)
        .toList();
  }

  /** Returns one approved company for a client. */
  @Transactional(readOnly = true)
  public PublicCompanyResponse getPublic(long companyId) {
    return companies.findById(companyId)
        .filter(Company::isOperational)
        .map(this::toPublic)
        .orElseThrow(() -> ApiException.notFound("company.notFound"));
  }

  /**
   * Company rating is the average rating of its cleaners. A separate company rating is planned
   * for the second stage of the project.
   */
  private PublicCompanyResponse toPublic(Company company) {
    List<StaffMember> staff = cleanerService.listStaff(company.getId());
    List<BigDecimal> ratings = staff.stream()
        .map(StaffMember::rating)
        .filter(Objects::nonNull)
        .toList();
    BigDecimal rating = ratings.isEmpty() ? null : ratings.stream()
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .divide(BigDecimal.valueOf(ratings.size()), RATING_SCALE, RoundingMode.HALF_UP);
    int completed = staff.stream().mapToInt(StaffMember::completedOrders).sum();
    return new PublicCompanyResponse(company.getId(), company.getName(),
        company.getServiceArea(), staff.size(), rating, completed);
  }
}
