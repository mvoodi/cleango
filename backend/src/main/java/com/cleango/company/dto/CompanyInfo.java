package com.cleango.company.dto;

/** What other modules need to know about a company. */
public record CompanyInfo(Long id, String name, Long ownerId, boolean operational) {
}
