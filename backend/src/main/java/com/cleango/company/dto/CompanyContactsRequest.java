package com.cleango.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The only company data that may change after approval; the rest was checked by documents. */
public record CompanyContactsRequest(
    @NotBlank @Size(max = 150) String contactPerson,
    @NotBlank @Size(max = 20) String contactPhone,
    @NotBlank @Size(max = 255) String serviceArea) {
}
