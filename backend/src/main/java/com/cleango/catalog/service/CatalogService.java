package com.cleango.catalog.service;

import com.cleango.catalog.domain.PriceCalculator;
import com.cleango.catalog.domain.ServiceOption;
import com.cleango.catalog.domain.ServiceType;
import com.cleango.catalog.domain.ServiceTypeRepository;
import com.cleango.catalog.dto.QuoteRequest;
import com.cleango.catalog.dto.QuoteResponse;
import com.cleango.catalog.dto.QuoteResponse.ChosenOption;
import com.cleango.catalog.dto.ServiceTypeResponse;
import com.cleango.common.error.ApiException;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side of the catalog and the authoritative price calculation. */
@Service
public class CatalogService {

  private final ServiceTypeRepository serviceTypes;
  private final CatalogMapper mapper;

  public CatalogService(ServiceTypeRepository serviceTypes, CatalogMapper mapper) {
    this.serviceTypes = serviceTypes;
    this.mapper = mapper;
  }

  /** Returns the services clients can order, with their active options. */
  @Transactional(readOnly = true)
  public List<ServiceTypeResponse> listActive() {
    return serviceTypes.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
        .map(service -> mapper.toServiceResponse(service, true))
        .toList();
  }

  /** Returns one service clients can order. */
  @Transactional(readOnly = true)
  public ServiceTypeResponse getActive(long serviceTypeId) {
    return mapper.toServiceResponse(findActive(serviceTypeId), true);
  }

  /**
   * Calculates the price on the server. The order form shows this result and the order module
   * stores it, so the client cannot change the price in the browser.
   */
  @Transactional(readOnly = true)
  public QuoteResponse quote(QuoteRequest request) {
    ServiceType service = findActive(request.serviceTypeId());
    List<ServiceOption> options = service.getOptions().stream()
        .filter(option -> request.optionIds().contains(option.getId()))
        .filter(ServiceOption::isActive)
        .toList();
    if (options.size() != request.optionIds().size()) {
      throw ApiException.badRequest("catalog.optionNotAvailable");
    }
    PriceCalculator.Quote quote =
        PriceCalculator.calculate(service, request.areaSquareMeters(), options);
    List<ChosenOption> chosen = options.stream()
        .map(option -> new ChosenOption(option.getId(), option.getName(), option.getPrice()))
        .toList();
    return new QuoteResponse(service.getId(), service.getName(), request.areaSquareMeters(),
        chosen, quote.basePrice(), quote.extraAreaPrice(), quote.optionsPrice(), quote.total(),
        quote.durationMinutes());
  }

  /** Fails unless every id belongs to a service clients can order. */
  @Transactional(readOnly = true)
  public void requireActiveServices(Collection<Long> serviceTypeIds) {
    long found = serviceTypes.findAllById(serviceTypeIds).stream()
        .filter(ServiceType::isActive)
        .count();
    if (found != serviceTypeIds.size()) {
      throw ApiException.badRequest("catalog.serviceNotFound");
    }
  }

  private ServiceType findActive(long serviceTypeId) {
    return serviceTypes.findById(serviceTypeId)
        .filter(ServiceType::isActive)
        .orElseThrow(() -> ApiException.notFound("catalog.serviceNotFound"));
  }
}
