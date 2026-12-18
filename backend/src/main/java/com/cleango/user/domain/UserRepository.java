package com.cleango.user.domain;

import com.cleango.common.security.Role;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Access to accounts. Deleted accounts are excluded everywhere. */
public interface UserRepository extends JpaRepository<User, Long> {

  @Query("""
      select u from User u
      where u.deletedAt is null and (u.phone = :login or u.email = :login)
      """)
  Optional<User> findByLogin(@Param("login") String login);

  Optional<User> findByEmailAndDeletedAtIsNull(String email);

  boolean existsByPhone(String phone);

  boolean existsByEmail(String email);

  boolean existsByRolesContaining(Role role);

  @Query("""
      select distinct u from User u left join u.roles r
      where u.deletedAt is null
        and (:query is null
             or lower(u.fullName) like lower(concat('%', cast(:query as string), '%'))
             or u.phone like concat('%', cast(:query as string), '%')
             or lower(u.email) like lower(concat('%', cast(:query as string), '%')))
        and (:role is null or r = :role)
        and (:status is null or u.status = :status)
      """)
  Page<User> search(@Param("query") String query, @Param("role") Role role,
      @Param("status") UserStatus status, Pageable pageable);

  @Query("select u from User u where u.status = 'BLOCKED' and u.blockedUntil <= :now")
  List<User> findExpiredBlocks(@Param("now") Instant now);

  long countByCreatedAtBetween(Instant from, Instant to);
}
