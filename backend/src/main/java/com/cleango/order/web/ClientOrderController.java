package com.cleango.order.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.ClientOnly;
import com.cleango.common.web.PageResponse;
import com.cleango.common.web.ReasonRequest;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.dto.CreateOrderRequest;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import com.cleango.order.dto.RepeatOrderRequest;
import com.cleango.order.service.OrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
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

/** Orders of the client, and the order card for everyone allowed to open it. */
@Tag(name = "Заказы")
@RestController
@RequestMapping("/api/orders")
public class ClientOrderController {

  private final OrderService orderService;

  public ClientOrderController(OrderService orderService) {
    this.orderService = orderService;
  }

  @PostMapping
  @ClientOnly
  @ResponseStatus(HttpStatus.CREATED)
  public OrderView create(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody CreateOrderRequest request) {
    return orderService.create(user, request);
  }

  @GetMapping
  @PreAuthorize("hasRole('CLIENT')")
  public PageResponse<OrderSummary> list(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam(required = false) OrderStatus status,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
      Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
      Instant to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return orderService.listClientOrders(user.id(), status, from, to, page, size);
  }

  @GetMapping("/{id}")
  public OrderView get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id) {
    return orderService.get(id, user);
  }

  @PostMapping("/{id}/cancel")
  @PreAuthorize("hasRole('CLIENT')")
  public OrderView cancel(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody ReasonRequest request) {
    return orderService.cancelByClient(user, id, request.reason());
  }

  @PostMapping("/{id}/repeat")
  @ClientOnly
  @ResponseStatus(HttpStatus.CREATED)
  public OrderView repeat(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody RepeatOrderRequest request) {
    return orderService.repeat(user, id, request.scheduledAt());
  }
}
