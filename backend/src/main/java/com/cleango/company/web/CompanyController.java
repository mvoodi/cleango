package com.cleango.company.web;

import com.cleango.cleaner.dto.StaffMember;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.company.dto.CompanyApplicationRequest;
import com.cleango.company.dto.CompanyContactsRequest;
import com.cleango.company.dto.CompanyResponse;
import com.cleango.company.dto.InvitationRequest;
import com.cleango.company.dto.InvitationResponse;
import com.cleango.company.service.CompanyApplicationService;
import com.cleango.company.service.CompanyStaffService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Company application and staff management by the company administrator. */
@Tag(name = "Компания")
@RestController
@RequestMapping("/api/company")
public class CompanyController {

  private final CompanyApplicationService applicationService;
  private final CompanyStaffService staffService;

  public CompanyController(CompanyApplicationService applicationService,
      CompanyStaffService staffService) {
    this.applicationService = applicationService;
    this.staffService = staffService;
  }

  @GetMapping
  public ResponseEntity<CompanyResponse> own(@AuthenticationPrincipal AuthenticatedUser user) {
    return ResponseEntity.of(applicationService.findOwn(user.id()));
  }

  @PostMapping("/application")
  @PreAuthorize("hasRole('CLIENT')")
  public CompanyResponse apply(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody CompanyApplicationRequest request) {
    return applicationService.submit(user.id(), request);
  }

  @PutMapping("/contacts")
  @PreAuthorize("hasRole('COMPANY_ADMIN')")
  public CompanyResponse updateContacts(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody CompanyContactsRequest request) {
    return applicationService.updateContacts(user.id(), request);
  }

  @GetMapping("/staff")
  @PreAuthorize("hasRole('COMPANY_ADMIN')")
  public List<StaffMember> staff(@AuthenticationPrincipal AuthenticatedUser user) {
    return staffService.listStaff(user.id());
  }

  @DeleteMapping("/staff/{cleanerId}")
  @PreAuthorize("hasRole('COMPANY_ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void removeStaff(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long cleanerId) {
    staffService.removeStaff(user.id(), cleanerId);
  }

  @GetMapping("/invitations")
  @PreAuthorize("hasRole('COMPANY_ADMIN')")
  public List<InvitationResponse> invitations(@AuthenticationPrincipal AuthenticatedUser user) {
    return staffService.listCompanyInvitations(user.id());
  }

  @PostMapping("/invitations")
  @PreAuthorize("hasRole('COMPANY_ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public InvitationResponse invite(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody InvitationRequest request) {
    return staffService.invite(user.id(), request.login());
  }
}
