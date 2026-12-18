package com.cleango.catalog.domain;

import org.springframework.data.jpa.repository.JpaRepository;

/** Access to service options. */
public interface ServiceOptionRepository extends JpaRepository<ServiceOption, Long> {
}
