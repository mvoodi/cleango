package com.cleango.company.service;

import com.cleango.company.domain.Company;
import com.cleango.company.dto.CompanyResponse;
import com.cleango.user.dto.UserSummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Entity to DTO mapping of companies. */
@Mapper
public interface CompanyMapper {

  @Mapping(target = "id", source = "company.id")
  @Mapping(target = "ownerName", source = "owner.fullName")
  @Mapping(target = "ownerPhone", source = "owner.phone")
  CompanyResponse toResponse(Company company, UserSummary owner);
}
