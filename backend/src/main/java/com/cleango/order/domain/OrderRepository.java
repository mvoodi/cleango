package com.cleango.order.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Access to orders. */
public interface OrderRepository extends JpaRepository<Order, Long> {

  @Query(value = "select nextval('order_number_seq')", nativeQuery = true)
  long nextNumber();

  Optional<Order> findByNumber(String number);

  /** A client's orders with optional status and period filters. */
  @Query("""
      select o from Order o
      where o.clientId = :clientId
        and (:status is null or o.status = :status)
        and (cast(:from as timestamp) is null or o.scheduledAt >= :from)
        and (cast(:to as timestamp) is null or o.scheduledAt < :to)
      order by o.scheduledAt desc
      """)
  Page<Order> findClientOrders(@Param("clientId") Long clientId,
      @Param("status") OrderStatus status, @Param("from") Instant from, @Param("to") Instant to,
      Pageable pageable);

  /** The open feed: orders nobody has taken yet, nearest first. */
  @Query("""
      select o from Order o
      where o.status = 'CREATED' and o.targetType = 'ANY' and o.scheduledAt > :now
        and o.clientId <> :viewerId
        and (:district is null or o.district = :district)
        and (:serviceTypeId is null or o.serviceTypeId = :serviceTypeId)
        and (cast(:from as timestamp) is null or o.scheduledAt >= :from)
        and (cast(:to as timestamp) is null or o.scheduledAt < :to)
        and (:minPrice is null or o.price >= :minPrice)
      order by o.scheduledAt asc
      """)
  List<Order> findFeed(@Param("now") Instant now, @Param("viewerId") Long viewerId,
      @Param("district") String district, @Param("serviceTypeId") Long serviceTypeId,
      @Param("from") Instant from, @Param("to") Instant to,
      @Param("minPrice") BigDecimal minPrice);

  List<Order> findByStatusAndTargetTypeAndTargetCleanerIdOrderByScheduledAtAsc(
      OrderStatus status, PerformerChoice targetType, Long targetCleanerId);

  List<Order> findByCleanerIdAndStatusInOrderByScheduledAtAsc(
      Long cleanerId, Collection<OrderStatus> statuses);

  Page<Order> findByCleanerIdAndStatusInOrderByScheduledAtDesc(
      Long cleanerId, Collection<OrderStatus> statuses, Pageable pageable);

  /** Orders of a company: assigned to its cleaners or addressed to it. */
  @Query("""
      select o from Order o
      where (o.companyId = :companyId or o.targetCompanyId = :companyId)
        and o.status in :statuses
      order by o.scheduledAt asc
      """)
  List<Order> findCompanyOrders(@Param("companyId") Long companyId,
      @Param("statuses") Collection<OrderStatus> statuses);

  /** Whether the cleaner already has work overlapping the given time. */
  @Query("""
      select count(o) > 0 from Order o
      where o.cleanerId = :cleanerId and o.status in :busy and o.id <> :excludedOrderId
        and o.scheduledAt < :endsAt and o.endsAt > :startsAt
      """)
  boolean isCleanerBusy(@Param("cleanerId") Long cleanerId, @Param("startsAt") Instant startsAt,
      @Param("endsAt") Instant endsAt, @Param("excludedOrderId") Long excludedOrderId,
      @Param("busy") Collection<OrderStatus> busy);

  List<Order> findByStatusAndScheduledAtLessThanEqual(OrderStatus status, Instant threshold);

  @Query("""
      select count(o) from Order o
      where o.cleanerId = :cleanerId and o.status = 'COMPLETED'
        and o.completedAt >= :from and o.completedAt < :to
      """)
  long countCompleted(@Param("cleanerId") Long cleanerId, @Param("from") Instant from,
      @Param("to") Instant to);

  @Query("""
      select coalesce(sum(o.price), 0) from Order o
      where o.cleanerId = :cleanerId and o.status = 'COMPLETED'
        and o.completedAt >= :from and o.completedAt < :to
      """)
  BigDecimal sumEarnings(@Param("cleanerId") Long cleanerId, @Param("from") Instant from,
      @Param("to") Instant to);

  /** Number of orders per status created in the period, for the admin statistics. */
  @Query("""
      select o.status, count(o) from Order o
      where o.createdAt >= :from and o.createdAt < :to
      group by o.status
      """)
  List<Object[]> countByStatus(@Param("from") Instant from, @Param("to") Instant to);

  @Query("""
      select o from Order o
      where (o.clientId = :userId or o.cleanerId = :userId) and o.status in :statuses
      """)
  List<Order> findActiveOfUser(@Param("userId") Long userId,
      @Param("statuses") Collection<OrderStatus> statuses);
}
