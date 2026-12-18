package com.cleango.user.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to saved addresses. */
public interface AddressRepository extends JpaRepository<Address, Long> {

  List<Address> findByUserIdAndDeletedAtIsNullOrderByCreatedAtAsc(Long userId);

  Optional<Address> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);
}
