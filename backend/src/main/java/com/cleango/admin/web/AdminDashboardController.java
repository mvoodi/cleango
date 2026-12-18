package com.cleango.admin.web;

import com.cleango.admin.dto.DashboardStats;
import com.cleango.admin.service.AdminStatsService;
import com.cleango.common.audit.AuditService;
import com.cleango.common.audit.AuditService.AuditEntry;
import com.cleango.common.web.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Dashboard figures and the journal of administrative actions. */
@Tag(name = "Администрирование: статистика и журнал")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

  private static final Duration DEFAULT_PERIOD = Duration.ofDays(30);

  private final AdminStatsService stats;
  private final AuditService audit;
  private final Clock clock;

  public AdminDashboardController(AdminStatsService stats, AuditService audit, Clock clock) {
    this.stats = stats;
    this.audit = audit;
    this.clock = clock;
  }

  @GetMapping("/stats")
  public DashboardStats stats(@RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {
    Instant end = to == null ? clock.instant() : to;
    Instant start = from == null ? end.minus(DEFAULT_PERIOD) : from;
    return stats.dashboard(start, end);
  }

  @GetMapping("/audit")
  public PageResponse<AuditEntry> audit(@RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "30") int size) {
    return audit.list(page, size);
  }
}
