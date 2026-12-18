package com.cleango.common.security;

import java.util.Optional;

/**
 * Loads the current roles of an active user for every authenticated request. Because roles are
 * read from the database, an approval or a block takes effect immediately, not after the access
 * token expires. Implemented by the user module.
 */
public interface PrincipalLoader {

  Optional<AuthenticatedUser> loadActiveUser(long userId);
}
