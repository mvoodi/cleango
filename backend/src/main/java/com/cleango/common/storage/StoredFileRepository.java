package com.cleango.common.storage;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Access to uploaded file metadata. */
public interface StoredFileRepository extends JpaRepository<StoredFile, UUID> {
}
