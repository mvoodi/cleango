package com.cleango.user.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** An address saved in a client's profile, for example "Дом" or "Офис". */
@Getter
@Entity
@Table(name = "addresses")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Address extends BaseEntity {

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(nullable = false)
  private String label;

  @Column(nullable = false)
  private String district;

  @Column(nullable = false)
  private String street;

  private String apartment;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  public Address(Long userId, String label, String district, String street, String apartment) {
    this.userId = userId;
    update(label, district, street, apartment);
  }

  public final void update(String label, String district, String street, String apartment) {
    this.label = label;
    this.district = district;
    this.street = street;
    this.apartment = apartment;
  }

  public void delete(Instant now) {
    deletedAt = now;
  }
}
