package com.cleango.order.domain;

import com.cleango.common.domain.BaseEntity;
import com.cleango.common.error.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A client's order. Every status change goes through {@link #moveTo}, which checks the
 * transition against {@link OrderStatus} and writes the history. The {@code version} column
 * gives optimistic locking, so two cleaners cannot accept the same order.
 */
@Getter
@Entity
@Table(name = "orders")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseEntity {

  @Column(nullable = false, unique = true)
  private String number;

  @Column(name = "client_id", nullable = false)
  private Long clientId;

  @Column(name = "service_type_id", nullable = false)
  private Long serviceTypeId;

  @Column(name = "service_name", nullable = false)
  private String serviceName;

  @Column(name = "area_sqm", nullable = false)
  private int areaSquareMeters;

  @Column(nullable = false)
  private String district;

  @Column(nullable = false)
  private String street;

  private String apartment;

  @Column(name = "scheduled_at", nullable = false)
  private Instant scheduledAt;

  @Column(name = "ends_at", nullable = false)
  private Instant endsAt;

  @Column(name = "duration_minutes", nullable = false)
  private int durationMinutes;

  private String comment;

  @Column(name = "base_price", nullable = false)
  private BigDecimal basePrice;

  @Column(name = "extra_area_price", nullable = false)
  private BigDecimal extraAreaPrice;

  @Column(name = "options_price", nullable = false)
  private BigDecimal optionsPrice;

  @Column(nullable = false)
  private BigDecimal price;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OrderStatus status;

  @Enumerated(EnumType.STRING)
  @Column(name = "target_type", nullable = false)
  private PerformerChoice targetType;

  @Column(name = "target_cleaner_id")
  private Long targetCleanerId;

  @Column(name = "target_company_id")
  private Long targetCompanyId;

  @Column(name = "cleaner_id")
  private Long cleanerId;

  @Column(name = "company_id")
  private Long companyId;

  @Column(name = "cancel_reason")
  private String cancelReason;

  @Enumerated(EnumType.STRING)
  @Column(name = "cancelled_by")
  private CancelledBy cancelledBy;

  @Column(name = "accepted_at")
  private Instant acceptedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Version
  private long version;

  @ElementCollection
  @CollectionTable(name = "order_options", joinColumns = @JoinColumn(name = "order_id"))
  private List<OrderOption> options = new ArrayList<>();

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
  @OrderBy("changedAt asc, id asc")
  private List<OrderStatusChange> history = new ArrayList<>();

  /** Everything the client decided on the order form, with the price from the catalog. */
  public record Draft(Long clientId, Long serviceTypeId, String serviceName, int areaSquareMeters,
      String district, String street, String apartment, Instant scheduledAt,
      int durationMinutes, String comment, BigDecimal basePrice, BigDecimal extraAreaPrice,
      BigDecimal optionsPrice, BigDecimal price, List<OrderOption> options,
      PerformerChoice targetType, Long targetCleanerId, Long targetCompanyId) {
  }

  /** Creates an order in status "Создан". */
  public static Order create(String number, Draft draft, Instant now) {
    Order order = new Order();
    order.number = number;
    order.clientId = draft.clientId();
    order.serviceTypeId = draft.serviceTypeId();
    order.serviceName = draft.serviceName();
    order.areaSquareMeters = draft.areaSquareMeters();
    order.district = draft.district();
    order.street = draft.street();
    order.apartment = draft.apartment();
    order.scheduledAt = draft.scheduledAt();
    order.durationMinutes = draft.durationMinutes();
    order.endsAt = draft.scheduledAt().plus(Duration.ofMinutes(draft.durationMinutes()));
    order.comment = draft.comment();
    order.basePrice = draft.basePrice();
    order.extraAreaPrice = draft.extraAreaPrice();
    order.optionsPrice = draft.optionsPrice();
    order.price = draft.price();
    order.options.addAll(draft.options());
    order.targetType = draft.targetType();
    order.targetCleanerId = draft.targetCleanerId();
    order.targetCompanyId = draft.targetCompanyId();
    order.status = OrderStatus.CREATED;
    order.history.add(new OrderStatusChange(order, null, OrderStatus.CREATED,
        draft.clientId(), null, now));
    return order;
  }

  /** A cleaner (or a company for its cleaner) takes the order: "Создан" to "Принят". */
  public void accept(long assignedCleanerId, Long assignedCompanyId, long actorId, Instant now) {
    moveTo(OrderStatus.ACCEPTED, actorId, null, now);
    cleanerId = assignedCleanerId;
    companyId = assignedCompanyId;
    acceptedAt = now;
    if (assignedCompanyId != null) {
      targetType = PerformerChoice.COMPANY;
      targetCompanyId = assignedCompanyId;
      targetCleanerId = null;
    }
  }

  /**
   * The assigned cleaner refuses, or the company removes the assignment: "Принят" back to
   * "Создан". A company order stays with the company; an independent cleaner's order returns to
   * the open feed.
   */
  public void release(long actorId, String note, Instant now) {
    moveTo(OrderStatus.CREATED, actorId, note, now);
    cleanerId = null;
    companyId = null;
    acceptedAt = null;
    if (targetType == PerformerChoice.CLEANER) {
      returnToFeed();
    }
  }

  /** The company gives an accepted order to another of its cleaners. */
  public void reassign(long newCleanerId, long actorId, Instant now) {
    if (status != OrderStatus.ACCEPTED || companyId == null) {
      throw ApiException.conflict("order.cannotReassign");
    }
    history.add(new OrderStatusChange(this, status, status, actorId, "reassigned", now));
    cleanerId = newCleanerId;
  }

  /** The cleaner who got a personal offer declines it; the order goes to the open feed. */
  public void declineOffer() {
    if (status != OrderStatus.CREATED || targetType != PerformerChoice.CLEANER) {
      throw ApiException.conflict("order.notAnOffer");
    }
    returnToFeed();
  }

  /**
   * The cleaner leaves for the address: allowed no earlier than {@code departureWindow} before
   * the cleaning time.
   */
  public void startTrip(long actorId, Duration departureWindow, Instant now) {
    if (now.isBefore(scheduledAt.minus(departureWindow))) {
      throw ApiException.conflict("order.tooEarlyToDepart", departureWindow.toHours());
    }
    moveTo(OrderStatus.EN_ROUTE, actorId, null, now);
  }

  public void startCleaning(long actorId, Instant now) {
    moveTo(OrderStatus.IN_PROGRESS, actorId, null, now);
  }

  public void complete(long actorId, Instant now) {
    moveTo(OrderStatus.COMPLETED, actorId, null, now);
    completedAt = now;
  }

  /**
   * Cancels the order. The client may cancel only before the cleaner leaves; the system only
   * cancels orders nobody accepted; support may cancel any active order.
   */
  public void cancel(CancelledBy by, Long actorId, String reason, Instant now) {
    boolean allowed = switch (by) {
      case CLIENT -> status.isCancellableByClient();
      case SYSTEM -> status == OrderStatus.CREATED;
      case SUPPORT -> status.isActive();
    };
    if (!allowed) {
      throw ApiException.conflict("order.cannotCancel");
    }
    moveTo(OrderStatus.CANCELLED, actorId, reason, now);
    cancelledBy = by;
    cancelReason = reason;
  }

  public boolean isInOpenFeed() {
    return status == OrderStatus.CREATED && targetType == PerformerChoice.ANY;
  }

  public boolean isAssignedTo(long userId) {
    return cleanerId != null && cleanerId == userId;
  }

  /** Whether the user is the client or the assigned cleaner of the order. */
  public boolean isParticipant(long userId) {
    return clientId == userId || isAssignedTo(userId);
  }

  private void returnToFeed() {
    targetType = PerformerChoice.ANY;
    targetCleanerId = null;
  }

  private void moveTo(OrderStatus target, Long actorId, String note, Instant now) {
    if (!status.canTransitionTo(target)) {
      throw ApiException.conflict("order.illegalTransition", status, target);
    }
    history.add(new OrderStatusChange(this, status, target, actorId, note, now));
    status = target;
  }
}
