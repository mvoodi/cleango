package com.cleango.user.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.user.dto.ProfileResponse;
import com.cleango.user.dto.UpdateProfileRequest;
import com.cleango.user.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own profile. */
@Tag(name = "Профиль")
@RestController
@RequestMapping("/api/me")
public class ProfileController {

  private final UserService userService;

  public ProfileController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping
  public ProfileResponse get(@AuthenticationPrincipal AuthenticatedUser user) {
    return userService.getProfile(user.id());
  }

  @PatchMapping
  public ProfileResponse update(
      @AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody UpdateProfileRequest request) {
    return userService.rename(user.id(), request.fullName());
  }
}
