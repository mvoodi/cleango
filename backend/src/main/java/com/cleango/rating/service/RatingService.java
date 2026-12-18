package com.cleango.rating.service;

import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.error.ApiException;
import com.cleango.common.web.PageResponse;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.dto.OrderParticipants;
import com.cleango.order.service.OrderProperties;
import com.cleango.order.service.OrderService;
import com.cleango.rating.domain.Rating;
import com.cleango.rating.domain.RatingDirection;
import com.cleango.rating.domain.RatingRepository;
import com.cleango.rating.dto.OrderRatingState;
import com.cleango.rating.dto.RateRequest;
import com.cleango.rating.dto.ReviewView;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mutual rating after a completed order. Each side rates once, within the rating window, and
 * the rating of the rated person is recalculated at once.
 */
@Service
public class RatingService {

  private static final int RATING_SCALE = 2;

  private final RatingRepository ratings;
  private final OrderService orderService;
  private final CleanerService cleanerService;
  private final UserService userService;
  private final OrderProperties orderProperties;
  private final Clock clock;

  public RatingService(RatingRepository ratings, OrderService orderService,
      CleanerService cleanerService, UserService userService, OrderProperties orderProperties,
      Clock clock) {
    this.ratings = ratings;
    this.orderService = orderService;
    this.cleanerService = cleanerService;
    this.userService = userService;
    this.orderProperties = orderProperties;
    this.clock = clock;
  }

  /** Rates the other side of a completed order. */
  @Transactional
  public OrderRatingState rate(long authorId, long orderId, RateRequest request) {
    OrderParticipants order = orderService.getParticipants(orderId);
    final RatingDirection direction = directionOf(order, authorId);
    if (order.status() != OrderStatus.COMPLETED) {
      throw ApiException.conflict("rating.orderNotCompleted");
    }
    if (clock.instant().isAfter(deadline(order))) {
      throw ApiException.conflict("rating.windowClosed", orderProperties.ratingWindow().toDays());
    }
    if (ratings.existsByOrderIdAndAuthorId(orderId, authorId)) {
      throw ApiException.conflict("rating.alreadyRated");
    }
    long targetId = direction == RatingDirection.CLIENT_TO_CLEANER
        ? order.cleanerId() : order.clientId();
    String comment = request.comment() == null || request.comment().isBlank()
        ? null : request.comment().trim();
    ratings.save(new Rating(orderId, authorId, targetId, direction, request.score(), comment));
    recalculate(targetId, direction);
    return state(orderId, authorId);
  }

  /** Returns whether the viewer may rate the order and the scores given so far. */
  @Transactional(readOnly = true)
  public OrderRatingState state(long orderId, long viewerId) {
    OrderParticipants order = orderService.getParticipants(orderId);
    directionOf(order, viewerId);
    List<Rating> given = ratings.findByOrderId(orderId);
    Optional<Rating> mine = given.stream()
        .filter(rating -> rating.getAuthorId().equals(viewerId)).findFirst();
    Optional<Rating> received = given.stream()
        .filter(rating -> rating.getTargetId().equals(viewerId)).findFirst();
    Instant deadline = order.completedAt() == null ? null : deadline(order);
    boolean canRate = order.status() == OrderStatus.COMPLETED && mine.isEmpty()
        && !clock.instant().isAfter(deadline);
    return new OrderRatingState(canRate, deadline, mine.map(Rating::getScore).orElse(null),
        mine.map(Rating::getComment).orElse(null),
        received.map(Rating::getScore).orElse(null));
  }

  /** Reviews clients left about a cleaner, newest first. */
  @Transactional(readOnly = true)
  public PageResponse<ReviewView> cleanerReviews(long cleanerId, int page, int size) {
    Page<Rating> result = ratings.findByTargetIdAndDirectionOrderByCreatedAtDesc(
        cleanerId, RatingDirection.CLIENT_TO_CLEANER, PageRequest.of(page, size));
    Map<Long, UserSummary> authors = userService.getSummaries(
        result.getContent().stream().map(Rating::getAuthorId).toList());
    return PageResponse.of(result, rating -> new ReviewView(rating.getId(), rating.getScore(),
        rating.getComment(), firstName(authors.get(rating.getAuthorId())),
        orderService.getParticipants(rating.getOrderId()).serviceName(),
        rating.getCreatedAt()));
  }

  /** Average of all scores given since the moment, for the admin statistics. */
  @Transactional(readOnly = true)
  public BigDecimal averageSince(Instant from) {
    Double average = ratings.averageSince(from);
    return average == null ? null
        : BigDecimal.valueOf(average).setScale(RATING_SCALE, RoundingMode.HALF_UP);
  }

  private RatingDirection directionOf(OrderParticipants order, long userId) {
    if (Objects.equals(order.clientId(), userId)) {
      return RatingDirection.CLIENT_TO_CLEANER;
    }
    if (Objects.equals(order.cleanerId(), userId)) {
      return RatingDirection.CLEANER_TO_CLIENT;
    }
    throw ApiException.forbidden("error.forbidden");
  }

  private Instant deadline(OrderParticipants order) {
    return order.completedAt().plus(orderProperties.ratingWindow());
  }

  private void recalculate(long targetId, RatingDirection direction) {
    Object[] row = ratings.aggregate(targetId, direction).get(0);
    BigDecimal average = BigDecimal.valueOf(((Number) row[0]).doubleValue())
        .setScale(RATING_SCALE, RoundingMode.HALF_UP);
    int count = ((Number) row[1]).intValue();
    if (direction == RatingDirection.CLIENT_TO_CLEANER) {
      cleanerService.updateRating(targetId, average, count);
    } else {
      userService.updateClientRating(targetId, average, count);
    }
  }

  private static String firstName(UserSummary author) {
    if (author == null) {
      return null;
    }
    String[] parts = author.fullName().trim().split("\\s+");
    return parts.length > 1 ? parts[1] : parts[0];
  }
}
