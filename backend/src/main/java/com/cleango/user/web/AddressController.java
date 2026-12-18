package com.cleango.user.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.user.dto.AddressRequest;
import com.cleango.user.dto.AddressResponse;
import com.cleango.user.service.AddressService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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

/** Saved addresses of the signed-in user. */
@Tag(name = "Профиль")
@RestController
@RequestMapping("/api/me/addresses")
public class AddressController {

  private final AddressService addressService;

  public AddressController(AddressService addressService) {
    this.addressService = addressService;
  }

  @GetMapping
  public List<AddressResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
    return addressService.list(user.id());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AddressResponse add(
      @AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody AddressRequest request) {
    return addressService.add(user.id(), request);
  }

  @PutMapping("/{id}")
  public AddressResponse update(
      @AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id,
      @Valid @RequestBody AddressRequest request) {
    return addressService.update(user.id(), id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
    addressService.delete(user.id(), id);
  }
}
