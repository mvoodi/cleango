package com.cleango.user.service;

import com.cleango.common.error.ApiException;
import com.cleango.user.domain.Address;
import com.cleango.user.domain.AddressRepository;
import com.cleango.user.dto.AddressRequest;
import com.cleango.user.dto.AddressResponse;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Addresses a client saves in the profile to reuse them in orders. */
@Service
public class AddressService {

  private static final int MAX_ADDRESSES = 10;

  private final AddressRepository addresses;
  private final UserMapper mapper;
  private final Clock clock;

  public AddressService(AddressRepository addresses, UserMapper mapper, Clock clock) {
    this.addresses = addresses;
    this.mapper = mapper;
    this.clock = clock;
  }

  /** Lists the user's addresses, oldest first. */
  @Transactional(readOnly = true)
  public List<AddressResponse> list(long userId) {
    return findAll(userId).stream().map(mapper::toResponse).toList();
  }

  /** Saves a new address. */
  @Transactional
  public AddressResponse add(long userId, AddressRequest request) {
    if (findAll(userId).size() >= MAX_ADDRESSES) {
      throw ApiException.conflict("address.limitReached", MAX_ADDRESSES);
    }
    Address address = new Address(userId, request.label(), request.district(), request.street(),
        request.apartment());
    return mapper.toResponse(addresses.save(address));
  }

  /** Changes an address of the user. */
  @Transactional
  public AddressResponse update(long userId, long addressId, AddressRequest request) {
    Address address = find(userId, addressId);
    address.update(request.label(), request.district(), request.street(), request.apartment());
    return mapper.toResponse(address);
  }

  /** Removes an address; past orders keep their own copy of it. */
  @Transactional
  public void delete(long userId, long addressId) {
    find(userId, addressId).delete(clock.instant());
  }

  private List<Address> findAll(long userId) {
    return addresses.findByUserIdAndDeletedAtIsNullOrderByCreatedAtAsc(userId);
  }

  private Address find(long userId, long addressId) {
    return addresses.findByIdAndUserIdAndDeletedAtIsNull(addressId, userId)
        .orElseThrow(() -> ApiException.notFound("address.notFound"));
  }
}
