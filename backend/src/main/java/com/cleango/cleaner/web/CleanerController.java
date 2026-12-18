package com.cleango.cleaner.web;

import com.cleango.cleaner.dto.CleanerApplicationRequest;
import com.cleango.cleaner.dto.CleanerProfileResponse;
import com.cleango.cleaner.dto.OnlineRequest;
import com.cleango.cleaner.service.CleanerApplicationService;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.ClientOnly;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Хочешь стать клинером?" application and the cleaner's own profile. */
@Tag(name = "Клинер")
@RestController
@RequestMapping("/api/cleaner")
public class CleanerController {

  private final CleanerApplicationService applicationService;

  public CleanerController(CleanerApplicationService applicationService) {
    this.applicationService = applicationService;
  }

  @GetMapping("/profile")
  public ResponseEntity<CleanerProfileResponse> profile(
      @AuthenticationPrincipal AuthenticatedUser user) {
    return ResponseEntity.of(applicationService.findOwn(user.id()));
  }

  @PostMapping("/application")
  @ClientOnly
  public CleanerProfileResponse apply(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody CleanerApplicationRequest request) {
    return applicationService.submit(user.id(), request);
  }

  @PatchMapping("/online")
  @PreAuthorize("hasRole('CLEANER')")
  public CleanerProfileResponse setOnline(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestBody OnlineRequest request) {
    return applicationService.setOnline(user.id(), request.online());
  }
}
