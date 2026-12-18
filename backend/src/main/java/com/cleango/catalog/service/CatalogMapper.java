package com.cleango.catalog.service;

import com.cleango.catalog.domain.ServiceOption;
import com.cleango.catalog.domain.ServiceType;
import com.cleango.catalog.dto.ServiceOptionResponse;
import com.cleango.catalog.dto.ServiceTypeResponse;
import java.util.Arrays;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Entity to DTO mapping of the catalog. */
@Mapper
public interface CatalogMapper {

  String LINE_SEPARATOR = "\n";

  @Mapping(target = "options", ignore = true)
  ServiceTypeResponse toResponseWithoutOptions(ServiceType serviceType);

  ServiceOptionResponse toResponse(ServiceOption option);

  default List<String> splitLines(String text) {
    return Arrays.stream(text.split(LINE_SEPARATOR)).map(String::trim)
        .filter(line -> !line.isEmpty()).toList();
  }

  /** Maps a service with the options the viewer may see. */
  default ServiceTypeResponse toServiceResponse(
      ServiceType serviceType, boolean onlyActiveOptions) {
    ServiceTypeResponse base = toResponseWithoutOptions(serviceType);
    List<ServiceOptionResponse> options = serviceType.getOptions().stream()
        .filter(option -> !onlyActiveOptions || option.isActive())
        .map(this::toResponse)
        .toList();
    return new ServiceTypeResponse(base.id(), base.name(), base.description(), base.workScope(),
        base.basePrice(), base.includedArea(), base.pricePerSquareMeter(),
        base.durationMinutes(), base.sortOrder(), base.active(), options);
  }
}
