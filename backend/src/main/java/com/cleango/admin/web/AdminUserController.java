package com.cleango.admin.web;

import com.cleango.admin.dto.BlockUserRequest;
import com.cleango.admin.dto.CreateOperatorRequest;
import com.cleango.admin.service.AdminUserService;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.Role;
import com.cleango.common.web.PageResponse;
import com.cleango.user.domain.UserStatus;
import com.cleango.user.dto.AdminUserView;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Account search, blocks and support operators. */
@Tag(name = "Администрирование: пользователи")
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

  private final AdminUserService adminUsers;

  public AdminUserController(AdminUserService adminUsers) {
    this.adminUsers = adminUsers;
  }

  @GetMapping
  public PageResponse<AdminUserView> search(
      @RequestParam(required = false) String query,
      @RequestParam(required = false) Role role,
      @RequestParam(required = false) UserStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return adminUsers.search(query, role, status, page, size);
  }

  @GetMapping("/{id}")
  public AdminUserView get(@PathVariable long id) {
    return adminUsers.get(id);
  }

  @PostMapping("/{id}/block")
  public AdminUserView block(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @Valid @RequestBody BlockUserRequest request) {
    return adminUsers.block(admin.id(), id, request.reason(), request.until());
  }

  @PostMapping("/{id}/unblock")
  public AdminUserView unblock(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id) {
    return adminUsers.unblock(admin.id(), id);
  }

  @PostMapping("/operators")
  @ResponseStatus(HttpStatus.CREATED)
  public AdminUserView createOperator(@AuthenticationPrincipal AuthenticatedUser admin,
      @Valid @RequestBody CreateOperatorRequest request) {
    return adminUsers.createOperator(admin.id(), request);
  }
}
