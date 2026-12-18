package com.cleango.rating.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A score from 1 to 5 with an optional review, given once per order by each side. */
@Getter
@Entity
@Table(name = "ratings")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Rating extends BaseEntity {

  public static final int MIN_SCORE = 1;
  public static final int MAX_SCORE = 5;

  @Column(name = "order_id", nullable = false)
  private Long orderId;

  @Column(name = "author_id", nullable = false)
  private Long authorId;

  @Column(name = "target_id", nullable = false)
  private Long targetId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private RatingDirection direction;

  @Column(nullable = false)
  private int score;

  private String comment;

  public Rating(Long orderId, Long authorId, Long targetId, RatingDirection direction, int score,
      String comment) {
    if (score < MIN_SCORE || score > MAX_SCORE) {
      throw new IllegalArgumentException("Score must be between 1 and 5");
    }
    this.orderId = orderId;
    this.authorId = authorId;
    this.targetId = targetId;
    this.direction = direction;
    this.score = score;
    this.comment = comment;
  }
}
