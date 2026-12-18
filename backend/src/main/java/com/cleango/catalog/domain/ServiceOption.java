package com.cleango.catalog.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** An extra paid task that can be added to a service, for example "wash the oven inside". */
@Getter
@Entity
@Table(name = "service_options")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ServiceOption extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "service_type_id")
  private ServiceType serviceType;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private BigDecimal price;

  @Column(name = "extra_minutes", nullable = false)
  private int extraMinutes;

  @Column(nullable = false)
  private boolean active = true;

  public ServiceOption(ServiceType serviceType, String name, BigDecimal price, int extraMinutes) {
    this.serviceType = serviceType;
    update(name, price, extraMinutes);
  }

  public final void update(String name, BigDecimal price, int extraMinutes) {
    this.name = name;
    this.price = price;
    this.extraMinutes = extraMinutes;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
