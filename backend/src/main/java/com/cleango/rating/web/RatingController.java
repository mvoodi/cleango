package com.cleango.rating.web;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.web.PageResponse;
import com.cleango.rating.dto.OrderRatingState;
import com.cleango.rating.dto.RateRequest;
import com.cleango.rating.dto.ReviewView;
import com.cleango.rating.service.RatingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Ratings of orders and public reviews of cleaners. */
@Tag(name = "Рейтинги и отзывы")
@RestController
public class RatingController {

  private final RatingService ratingService;

  public RatingController(RatingService ratingService) {
    this.ratingService = ratingService;
  }

  @GetMapping("/api/orders/{orderId}/rating")
  public OrderRatingState state(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long orderId) {
    return ratingService.state(orderId, user.id());
  }

  @PostMapping("/api/orders/{orderId}/rating")
  public OrderRatingState rate(@AuthenticationPrincipal AuthenticatedUser user,
      @PathVariable long orderId, @Valid @RequestBody RateRequest request) {
    return ratingService.rate(user.id(), orderId, request);
  }

  @GetMapping("/api/cleaners/public/{cleanerId}/reviews")
  public PageResponse<ReviewView> cleanerReviews(@PathVariable long cleanerId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    return ratingService.cleanerReviews(cleanerId, page, size);
  }
}
