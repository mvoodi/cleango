package com.cleango.order.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.order.dto.CleanerStats;
import com.cleango.order.dto.FeedItem;
import com.cleango.order.dto.OrderSummary;
import com.cleango.order.dto.OrderView;
import com.cleango.order.dto.StatusChangeRequest;
import com.cleango.order.service.CleanerOrderService;
import com.cleango.order.service.CleanerOrderService.FeedFilter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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

/** The cleaner's work screen: feed, offers, own orders and status changes. */
@Tag(name = "Заказы: клинер")
@RestController
@RequestMapping("/api/cleaner/orders")
@PreAuthorize("hasRole('CLEANER')")
public class CleanerOrderController {

  private final CleanerOrderService cleanerOrders;

  public CleanerOrderController(CleanerOrderService cleanerOrders) {
    this.cleanerOrders = cleanerOrders;
  }

  /** Optional comment of a cleaner who refuses an order. */
  public record RefuseRequest(String reason) {
  }

  @GetMapping("/feed")
  public List<FeedItem> feed(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam(required = false) String district,
      @RequestParam(required = false) Long serviceTypeId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
      Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
      Instant to,
      @RequestParam(required = false) BigDecimal minPrice) {
    return cleanerOrders.feed(user.id(),
        new FeedFilter(district, serviceTypeId, from, to, minPrice));
  }

  @GetMapping("/offers")
  public List<FeedItem> offers(@AuthenticationPrincipal AuthenticatedUser user) {
    return cleanerOrders.offers(user.id());
  }

  @GetMapping("/active")
  public List<OrderSummary> active(@AuthenticationPrincipal AuthenticatedUser user) {
    return cleanerOrders.activeOrders(user.id());
  }

  @GetMapping("/history")
  public PageResponse<OrderSummary> history(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return cleanerOrders.history(user.id(), page, size);
  }

  @GetMapping("/stats")
  public CleanerStats stats(@AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
    return cleanerOrders.stats(user.id(), from, to);
  }

  @PostMapping("/{id}/accept")
  public OrderView accept(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    return cleanerOrders.accept(user, id);
  }

  @PostMapping("/{id}/decline-offer")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void declineOffer(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id) {
    cleanerOrders.declineOffer(user, id);
  }

  @PostMapping("/{id}/refuse")
  public OrderView refuse(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @RequestBody(required = false) RefuseRequest request) {
    return cleanerOrders.refuse(user, id, request == null ? null : request.reason());
  }

  @PostMapping("/{id}/status")
  public OrderView changeStatus(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long id, @Valid @RequestBody StatusChangeRequest request) {
    return cleanerOrders.advance(user, id, request.status());
  }
}
