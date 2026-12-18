package com.cleango.company.web;

import com.cleango.company.dto.PublicCompanyResponse;
import com.cleango.company.service.CompanyService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Approved companies shown to clients when they choose a performer. */
@Tag(name = "Компания")
@RestController
@RequestMapping("/api/companies/public")
public class PublicCompanyController {

  private final CompanyService companyService;

  public PublicCompanyController(CompanyService companyService) {
    this.companyService = companyService;
  }

  @GetMapping
  public List<PublicCompanyResponse> list() {
    return companyService.listPublic();
  }

  @GetMapping("/{id}")
  public PublicCompanyResponse get(@PathVariable long id) {
    return companyService.getPublic(id);
  }
}
