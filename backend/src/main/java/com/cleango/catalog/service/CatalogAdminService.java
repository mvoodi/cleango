package com.cleango.catalog.service;

import com.cleango.catalog.domain.ServiceOption;
import com.cleango.catalog.domain.ServiceOptionRepository;
import com.cleango.catalog.domain.ServiceType;
import com.cleango.catalog.domain.ServiceTypeRepository;
import com.cleango.catalog.dto.ServiceOptionRequest;
import com.cleango.catalog.dto.ServiceOptionResponse;
import com.cleango.catalog.dto.ServiceTypeRequest;
import com.cleango.catalog.dto.ServiceTypeResponse;
import com.cleango.common.audit.AuditAction;
import com.cleango.common.audit.AuditService;
import com.cleango.common.error.ApiException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Catalog management by the main administrator. Services are hidden instead of deleted, because
 * past orders refer to them.
 */
@Service
public class CatalogAdminService {

  private static final String SERVICE_TARGET = "SERVICE_TYPE";
  private static final String OPTION_TARGET = "SERVICE_OPTION";

  private final ServiceTypeRepository serviceTypes;
  private final ServiceOptionRepository options;
  private final CatalogMapper mapper;
  private final AuditService audit;

  public CatalogAdminService(ServiceTypeRepository serviceTypes,
      ServiceOptionRepository options, CatalogMapper mapper, AuditService audit) {
    this.serviceTypes = serviceTypes;
    this.options = options;
    this.mapper = mapper;
    this.audit = audit;
  }

  /** Lists all services including hidden ones. */
  @Transactional(readOnly = true)
  public List<ServiceTypeResponse> listAll() {
    return serviceTypes.findAllByOrderBySortOrderAscIdAsc().stream()
        .map(service -> mapper.toServiceResponse(service, false))
        .toList();
  }

  /** Adds a service to the catalog. */
  @Transactional
  public ServiceTypeResponse createService(long adminId, ServiceTypeRequest request) {
    ServiceType service = serviceTypes.save(new ServiceType(toDetails(request)));
    audit.record(adminId, AuditAction.SERVICE_CREATED, SERVICE_TARGET, service.getId(),
        service.getName());
    return mapper.toServiceResponse(service, false);
  }

  /** Changes a service; the price of existing orders stays as it was. */
  @Transactional
  public ServiceTypeResponse updateService(long adminId, long serviceId,
      ServiceTypeRequest request) {
    ServiceType service = findService(serviceId);
    service.update(toDetails(request));
    audit.record(adminId, AuditAction.SERVICE_UPDATED, SERVICE_TARGET, serviceId,
        service.getName());
    return mapper.toServiceResponse(service, false);
  }

  /** Shows or hides a service for clients. */
  @Transactional
  public ServiceTypeResponse setServiceActive(long adminId, long serviceId, boolean active) {
    ServiceType service = findService(serviceId);
    service.setActive(active);
    audit.record(adminId, AuditAction.SERVICE_UPDATED, SERVICE_TARGET, serviceId,
        active ? "shown" : "hidden");
    return mapper.toServiceResponse(service, false);
  }

  /** Adds an option to a service. */
  @Transactional
  public ServiceOptionResponse addOption(long adminId, long serviceId,
      ServiceOptionRequest request) {
    ServiceOption option = options.save(new ServiceOption(findService(serviceId),
        request.name(), request.price(), request.extraMinutes()));
    audit.record(adminId, AuditAction.OPTION_CREATED, OPTION_TARGET, option.getId(),
        option.getName());
    return mapper.toResponse(option);
  }

  /** Changes an option. */
  @Transactional
  public ServiceOptionResponse updateOption(long adminId, long optionId,
      ServiceOptionRequest request) {
    ServiceOption option = findOption(optionId);
    option.update(request.name(), request.price(), request.extraMinutes());
    audit.record(adminId, AuditAction.OPTION_UPDATED, OPTION_TARGET, optionId, option.getName());
    return mapper.toResponse(option);
  }

  /** Shows or hides an option for clients. */
  @Transactional
  public ServiceOptionResponse setOptionActive(long adminId, long optionId, boolean active) {
    ServiceOption option = findOption(optionId);
    option.setActive(active);
    audit.record(adminId, AuditAction.OPTION_UPDATED, OPTION_TARGET, optionId,
        active ? "shown" : "hidden");
    return mapper.toResponse(option);
  }

  private ServiceType.Details toDetails(ServiceTypeRequest request) {
    return new ServiceType.Details(request.name().trim(), request.description().trim(),
        String.join(CatalogMapper.LINE_SEPARATOR, request.workScope()), request.basePrice(),
        request.includedArea(), request.pricePerSquareMeter(), request.durationMinutes(),
        request.sortOrder());
  }

  private ServiceType findService(long serviceId) {
    return serviceTypes.findById(serviceId)
        .orElseThrow(() -> ApiException.notFound("catalog.serviceNotFound"));
  }

  private ServiceOption findOption(long optionId) {
    return options.findById(optionId)
        .orElseThrow(() -> ApiException.notFound("catalog.optionNotFound"));
  }
}
