package com.cleango.catalog.web;

import com.cleango.catalog.dto.ActivationRequest;
import com.cleango.catalog.dto.ServiceOptionRequest;
import com.cleango.catalog.dto.ServiceOptionResponse;
import com.cleango.catalog.dto.ServiceTypeRequest;
import com.cleango.catalog.dto.ServiceTypeResponse;
import com.cleango.catalog.service.CatalogAdminService;
import com.cleango.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Catalog and price management by the main administrator. */
@Tag(name = "Администрирование: каталог")
@RestController
@RequestMapping("/api/admin/catalog")
@PreAuthorize("hasRole('ADMIN')")
public class CatalogAdminController {

  private final CatalogAdminService adminService;

  public CatalogAdminController(CatalogAdminService adminService) {
    this.adminService = adminService;
  }

  @GetMapping("/services")
  public List<ServiceTypeResponse> list() {
    return adminService.listAll();
  }

  @PostMapping("/services")
  @ResponseStatus(HttpStatus.CREATED)
  public ServiceTypeResponse create(@AuthenticationPrincipal AuthenticatedUser admin,
      @Valid @RequestBody ServiceTypeRequest request) {
    return adminService.createService(admin.id(), request);
  }

  @PutMapping("/services/{id}")
  public ServiceTypeResponse update(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @Valid @RequestBody ServiceTypeRequest request) {
    return adminService.updateService(admin.id(), id, request);
  }

  @PatchMapping("/services/{id}/active")
  public ServiceTypeResponse setActive(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @RequestBody ActivationRequest request) {
    return adminService.setServiceActive(admin.id(), id, request.active());
  }

  @PostMapping("/services/{id}/options")
  @ResponseStatus(HttpStatus.CREATED)
  public ServiceOptionResponse addOption(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @Valid @RequestBody ServiceOptionRequest request) {
    return adminService.addOption(admin.id(), id, request);
  }

  @PutMapping("/options/{id}")
  public ServiceOptionResponse updateOption(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @Valid @RequestBody ServiceOptionRequest request) {
    return adminService.updateOption(admin.id(), id, request);
  }

  @PatchMapping("/options/{id}/active")
  public ServiceOptionResponse setOptionActive(@AuthenticationPrincipal AuthenticatedUser admin,
      @PathVariable long id, @RequestBody ActivationRequest request) {
    return adminService.setOptionActive(admin.id(), id, request.active());
  }
}
