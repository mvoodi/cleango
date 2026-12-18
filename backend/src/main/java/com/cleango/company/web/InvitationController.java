package com.cleango.company.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.company.dto.InvitationResponse;
import com.cleango.company.service.CompanyStaffService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Invitations to a company's staff, as the invited user sees them. */
@Tag(name = "Компания")
@RestController
@RequestMapping("/api/invitations")
public class InvitationController {

  private final CompanyStaffService staffService;

  public InvitationController(CompanyStaffService staffService) {
    this.staffService = staffService;
  }

  @GetMapping
  public List<InvitationResponse> pending(@AuthenticationPrincipal AuthenticatedUser user) {
    return staffService.listPendingForUser(user.id());
  }

  @PostMapping("/{id}/accept")
  public InvitationResponse accept(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    return staffService.accept(user.id(), id);
  }

  @PostMapping("/{id}/decline")
  public InvitationResponse decline(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    return staffService.decline(user.id(), id);
  }
}
