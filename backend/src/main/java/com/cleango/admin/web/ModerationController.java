package com.cleango.admin.web;

import com.cleango.cleaner.dto.CleanerApplicationView;
import com.cleango.cleaner.service.CleanerModerationService;
import com.cleango.common.domain.VerificationStatus;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.common.web.ReasonRequest;
import com.cleango.company.dto.CompanyResponse;
import com.cleango.company.service.CompanyModerationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Review queue of cleaner and company applications, and company blocking. */
@Tag(name = "Администрирование: заявки")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class ModerationController {

  private final CleanerModerationService cleanerModeration;
  private final CompanyModerationService companyModeration;

  public ModerationController(CleanerModerationService cleanerModeration,
      CompanyModerationService companyModeration) {
    this.cleanerModeration = cleanerModeration;
    this.companyModeration = companyModeration;
  }

  @GetMapping("/applications/cleaners")
  public PageResponse<CleanerApplicationView> cleanerApplications(
      @RequestParam(defaultValue = "PENDING") VerificationStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return cleanerModeration.list(status, page, size);
  }

  @GetMapping("/applications/cleaners/{userId}")
  public CleanerApplicationView cleanerApplication(@PathVariable long userId) {
    return cleanerModeration.get(userId);
  }

  @PostMapping("/applications/cleaners/{userId}/approve")
  public CleanerApplicationView approveCleaner(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long userId) {
    return cleanerModeration.approve(admin.id(), userId);
  }

  @PostMapping("/applications/cleaners/{userId}/reject")
  public CleanerApplicationView rejectCleaner(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long userId, @Valid @RequestBody ReasonRequest request) {
    return cleanerModeration.reject(admin.id(), userId, request.reason());
  }

  @GetMapping("/applications/companies")
  public PageResponse<CompanyResponse> companyApplications(
      @RequestParam(defaultValue = "PENDING") VerificationStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return companyModeration.list(status, page, size);
  }

  @GetMapping("/applications/companies/{id}")
  public CompanyResponse companyApplication(@PathVariable long id) {
    return companyModeration.get(id);
  }

  @PostMapping("/applications/companies/{id}/approve")
  public CompanyResponse approveCompany(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id) {
    return companyModeration.approve(admin.id(), id);
  }

  @PostMapping("/applications/companies/{id}/reject")
  public CompanyResponse rejectCompany(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @Valid @RequestBody ReasonRequest request) {
    return companyModeration.reject(admin.id(), id, request.reason());
  }

  @PostMapping("/companies/{id}/block")
  public CompanyResponse blockCompany(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @Valid @RequestBody ReasonRequest request) {
    return companyModeration.block(admin.id(), id, request.reason());
  }

  @PostMapping("/companies/{id}/unblock")
  public CompanyResponse unblockCompany(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id) {
    return companyModeration.unblock(admin.id(), id);
  }
}
