package com.cleango.order.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.ReasonRequest;
import com.cleango.order.dto.OrderView;
import com.cleango.order.service.SupportOrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Order search and forced cancellation for support operators. */
@Tag(name = "Заказы: поддержка")
@RestController
@RequestMapping("/api/support/orders")
@PreAuthorize("hasAnyRole('SUPPORT', 'ADMIN')")
public class SupportOrderController {

  private final SupportOrderService supportOrders;

  public SupportOrderController(SupportOrderService supportOrders) {
    this.supportOrders = supportOrders;
  }

  @GetMapping("/by-number/{number}")
  public OrderView findByNumber(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable String number) {
    return supportOrders.findByNumber(number, user);
  }

  @PostMapping("/{id}/cancel")
  public OrderView cancel(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody ReasonRequest request) {
    return supportOrders.forceCancel(user, id, request.reason());
  }
}
