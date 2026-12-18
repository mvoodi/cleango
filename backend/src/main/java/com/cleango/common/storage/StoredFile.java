package com.cleango.common.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Metadata of an uploaded file; the bytes live on disk under the upload directory. */
@Getter
@Entity
@Table(name = "stored_files")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoredFile {

  @Id
  private UUID id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private FileCategory category;

  @Column(name = "original_name", nullable = false)
  private String originalName;

  @Column(name = "content_type", nullable = false)
  private String contentType;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @Column(name = "storage_path", nullable = false)
  private String storagePath;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  StoredFile(UUID id, Long ownerId, FileCategory category, String originalName,
      String contentType, long sizeBytes, String storagePath, Instant createdAt) {
    this.id = id;
    this.ownerId = ownerId;
    this.category = category;
    this.originalName = originalName;
    this.contentType = contentType;
    this.sizeBytes = sizeBytes;
    this.storagePath = storagePath;
    this.createdAt = createdAt;
  }
}
