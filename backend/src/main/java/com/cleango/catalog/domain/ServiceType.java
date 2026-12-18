package com.cleango.catalog.domain;

import com.cleango.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A kind of cleaning. The base price covers {@code includedArea} square meters; every extra
 * square meter costs {@code pricePerSquareMeter}.
 */
@Getter
@Entity
@Table(name = "service_types")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ServiceType extends BaseEntity {

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private String description;

  /** Work included in the service, one item per line. */
  @Column(name = "work_scope", nullable = false)
  private String workScope;

  @Column(name = "base_price", nullable = false)
  private BigDecimal basePrice;

  @Column(name = "included_area", nullable = false)
  private int includedArea;

  @Column(name = "price_per_sqm", nullable = false)
  private BigDecimal pricePerSquareMeter;

  @Column(name = "duration_minutes", nullable = false)
  private int durationMinutes;

  @Column(name = "sort_order", nullable = false)
  private int sortOrder;

  @Column(nullable = false)
  private boolean active = true;

  @OneToMany(mappedBy = "serviceType")
  @OrderBy("id")
  private List<ServiceOption> options = new ArrayList<>();

  /** Everything an administrator can set about a service. */
  public record Details(String name, String description, String workScope, BigDecimal basePrice,
      int includedArea, BigDecimal pricePerSquareMeter, int durationMinutes, int sortOrder) {
  }

  public ServiceType(Details details) {
    update(details);
  }

  public final void update(Details details) {
    name = details.name();
    description = details.description();
    workScope = details.workScope();
    basePrice = details.basePrice();
    includedArea = details.includedArea();
    pricePerSquareMeter = details.pricePerSquareMeter();
    durationMinutes = details.durationMinutes();
    sortOrder = details.sortOrder();
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
