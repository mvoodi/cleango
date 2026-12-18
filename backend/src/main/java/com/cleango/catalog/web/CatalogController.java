package com.cleango.catalog.web;

import com.cleango.catalog.dto.QuoteRequest;
import com.cleango.catalog.dto.QuoteResponse;
import com.cleango.catalog.dto.ServiceTypeResponse;
import com.cleango.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public catalog: available to guests too. */
@Tag(name = "Каталог")
@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

  private final CatalogService catalogService;

  public CatalogController(CatalogService catalogService) {
    this.catalogService = catalogService;
  }

  @GetMapping("/services")
  public List<ServiceTypeResponse> list() {
    return catalogService.listActive();
  }

  @GetMapping("/services/{id}")
  public ServiceTypeResponse get(@PathVariable long id) {
    return catalogService.getActive(id);
  }

  @PostMapping("/quote")
  public QuoteResponse quote(@Valid @RequestBody QuoteRequest request) {
    return catalogService.quote(request);
  }
}
