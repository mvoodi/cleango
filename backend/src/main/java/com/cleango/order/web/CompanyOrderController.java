package com.cleango.order.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.dto.AssignCleanerRequest;
import com.cleango.order.dto.FeedItem;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import com.cleango.order.dto.StaffAvailability;
import com.cleango.order.service.CompanyOrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Order board of a company administrator. */
@Tag(name = "Заказы: компания")
@RestController
@RequestMapping("/api/company/orders")
@PreAuthorize("hasRole('COMPANY_ADMIN')")
public class CompanyOrderController {

  private final CompanyOrderService companyOrders;

  public CompanyOrderController(CompanyOrderService companyOrders) {
    this.companyOrders = companyOrders;
  }

  @GetMapping
  public List<OrderSummary> list(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam(required = false) Set<OrderStatus> statuses) {
    Set<OrderStatus> filter = statuses == null || statuses.isEmpty()
        ? OrderStatus.ACTIVE : statuses;
    return companyOrders.list(user.id(), filter);
  }

  @GetMapping("/feed")
  public List<FeedItem> feed(@AuthenticationPrincipal AuthenticatedUser user) {
    return companyOrders.feed(user.id());
  }

  @GetMapping("/{id}/staff")
  public List<StaffAvailability> staff(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    return companyOrders.staffForOrder(user.id(), id);
  }

  @PostMapping("/{id}/assign")
  public OrderView assign(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody AssignCleanerRequest request) {
    return companyOrders.assign(user, id, request.cleanerId());
  }

  @PostMapping("/{id}/unassign")
  public OrderView unassign(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    return companyOrders.unassign(user, id);
  }
}
