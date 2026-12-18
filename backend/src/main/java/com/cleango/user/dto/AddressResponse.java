package com.cleango.user.dto;

/** A saved address. */
public record AddressResponse(
    Long id, String label, String district, String street, String apartment) {
}
