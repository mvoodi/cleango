package com.cleango.catalog.domain;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to the service catalog. */
public interface ServiceTypeRepository extends JpaRepository<ServiceType, Long> {

  @EntityGraph(attributePaths = "options")
  List<ServiceType> findByActiveTrueOrderBySortOrderAscIdAsc();

  @EntityGraph(attributePaths = "options")
  List<ServiceType> findAllByOrderBySortOrderAscIdAsc();
}
