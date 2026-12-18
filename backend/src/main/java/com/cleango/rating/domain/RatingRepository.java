package com.cleango.rating.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Access to ratings. */
public interface RatingRepository extends JpaRepository<Rating, Long> {

  boolean existsByOrderIdAndAuthorId(Long orderId, Long authorId);

  Optional<Rating> findByOrderIdAndAuthorId(Long orderId, Long authorId);

  List<Rating> findByOrderId(Long orderId);

  Page<Rating> findByTargetIdAndDirectionOrderByCreatedAtDesc(
      Long targetId, RatingDirection direction, Pageable pageable);

  /** Average score and number of scores a user received in one direction. */
  @Query("""
      select avg(r.score), count(r) from Rating r
      where r.targetId = :targetId and r.direction = :direction
      """)
  List<Object[]> aggregate(@Param("targetId") Long targetId,
      @Param("direction") RatingDirection direction);

  @Query("select avg(r.score) from Rating r where r.createdAt >= :from")
  Double averageSince(@Param("from") Instant from);
}
