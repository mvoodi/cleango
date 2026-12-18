package com.cleango.admin.service;

import com.cleango.admin.dto.DashboardStats;
import com.cleango.cleaner.service.CleanerModerationService;
import com.cleango.company.service.CompanyModerationService;
import com.cleango.order.domain.OrderStatus;
import com.cleango.order.service.OrderService;
import com.cleango.rating.service.RatingService;
import com.cleango.user.service.UserService;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Figures for the administrator's dashboard. */
@Service
public class AdminStatsService {

  private final OrderService orderService;
  private final UserService userService;
  private final RatingService ratingService;
  private final CleanerModerationService cleanerModeration;
  private final CompanyModerationService companyModeration;

  public AdminStatsService(OrderService orderService, UserService userService,
      RatingService ratingService, CleanerModerationService cleanerModeration,
      CompanyModerationService companyModeration) {
    this.orderService = orderService;
    this.userService = userService;
    this.ratingService = ratingService;
    this.cleanerModeration = cleanerModeration;
    this.companyModeration = companyModeration;
  }

  /** Orders by status, new users and the average rating for the period. */
  @Transactional(readOnly = true)
  public DashboardStats dashboard(Instant from, Instant to) {
    Map<OrderStatus, Long> byStatus = orderService.countByStatus(from, to);
    long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
    return new DashboardStats(from, to, byStatus, total,
        userService.countRegisteredBetween(from, to), ratingService.averageSince(from),
        cleanerModeration.countPending(), companyModeration.countPending());
  }
}
