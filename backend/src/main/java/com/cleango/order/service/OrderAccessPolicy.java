package com.cleango.order.service;

import com.cleango.cleaner.dto.CleanerWorkInfo;
import com.cleango.cleaner.service.CleanerService;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.Role;
import com.cleango.company.service.CompanyService;
import com.cleango.order.domain.Order;
import com.cleango.order.domain.PerformerChoice;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Decides who may open an order and who may see its full address and phones (appendix A of
 * the specification: everybody sees only their own orders).
 */
@Component
public class OrderAccessPolicy {

  private final CleanerService cleanerService;
  private final CompanyService companyService;

  public OrderAccessPolicy(CleanerService cleanerService, CompanyService companyService) {
    this.cleanerService = cleanerService;
    this.companyService = companyService;
  }

  /** Whether the user may open the order card at all. */
  public boolean canView(Order order, AuthenticatedUser user) {
    if (hasFullAccess(order, user)) {
      return true;
    }
    if (isOfferedTo(order, user) || isCompanyCandidate(order, user)) {
      return true;
    }
    return order.isInOpenFeed() && user.hasRole(Role.CLEANER)
        && cleanerService.findWorkInfo(user.id())
            .map(CleanerWorkInfo::mayTakeFeedOrders)
            .orElse(false);
  }

  /**
   * Whether the user sees the full address and the client's phone: the client, the assigned
   * cleaner, the company that took the order and staff of the platform.
   */
  public boolean hasFullAccess(Order order, AuthenticatedUser user) {
    if (user.hasRole(Role.SUPPORT) || user.hasRole(Role.ADMIN)) {
      return true;
    }
    if (order.isParticipant(user.id())) {
      return true;
    }
    return order.getCompanyId() != null
        && companyOf(user).map(id -> id.equals(order.getCompanyId())).orElse(false);
  }

  private boolean isOfferedTo(Order order, AuthenticatedUser user) {
    return order.getTargetType() == PerformerChoice.CLEANER
        && Objects.equals(order.getTargetCleanerId(), user.id());
  }

  private boolean isCompanyCandidate(Order order, AuthenticatedUser user) {
    Optional<Long> companyId = companyOf(user);
    if (companyId.isEmpty()) {
      return false;
    }
    return order.isInOpenFeed() || companyId.get().equals(order.getTargetCompanyId());
  }

  private Optional<Long> companyOf(AuthenticatedUser user) {
    return user.hasRole(Role.COMPANY_ADMIN)
        ? companyService.findOperationalCompanyOf(user.id())
        : Optional.empty();
  }
}
