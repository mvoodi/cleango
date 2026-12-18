package com.cleango.common.storage;

import com.cleango.common.error.ApiException;
import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.security.Role;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.util.Collection;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploaded files on the local disk (a Docker volume in production) and guards access to
 * private ones. Files get random names, so the original name never becomes part of a path.
 */
@Service
public class FileStorageService {

  private final StoredFileRepository repository;
  private final Path rootDirectory;
  private final Clock clock;

  public FileStorageService(
      StoredFileRepository repository,
      @Value("${cleango.storage.upload-dir}") String uploadDirectory,
      Clock clock) {
    this.repository = repository;
    this.rootDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    this.clock = clock;
  }

  /** Saves an upload of the given category that belongs to the user. */
  @Transactional
  public StoredFile store(long ownerId, FileCategory category, MultipartFile upload) {
    if (upload.isEmpty() || !category.accepts(upload.getContentType())) {
      throw ApiException.badRequest("file.unsupportedType");
    }
    try (InputStream input = upload.getInputStream()) {
      return save(ownerId, category, upload.getOriginalFilename(), upload.getContentType(),
          upload.getSize(), input);
    } catch (IOException exception) {
      throw new UncheckedIOException("Could not store upload", exception);
    }
  }

  /** Saves file bytes produced by the application itself, for example demo pictures. */
  @Transactional
  public StoredFile storeBytes(long ownerId, FileCategory category, String fileName,
      String contentType, byte[] content) {
    if (!category.accepts(contentType)) {
      throw ApiException.badRequest("file.unsupportedType");
    }
    try (InputStream input = new ByteArrayInputStream(content)) {
      return save(ownerId, category, fileName, contentType, content.length, input);
    } catch (IOException exception) {
      throw new UncheckedIOException("Could not store file", exception);
    }
  }

  private StoredFile save(long ownerId, FileCategory category, String fileName,
      String contentType, long size, InputStream input) throws IOException {
    UUID id = UUID.randomUUID();
    Path target = rootDirectory.resolve(category.name().toLowerCase()).resolve(id.toString());
    Files.createDirectories(target.getParent());
    Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
    String originalName = fileName == null ? id.toString() : fileName;
    return repository.save(new StoredFile(id, ownerId, category, originalName, contentType,
        size, rootDirectory.relativize(target).toString(), clock.instant()));
  }

  /** Returns a public file such as a cleaner's photo. */
  @Transactional(readOnly = true)
  public StoredFileContent loadPublic(UUID id) {
    StoredFile file = find(id);
    if (!file.getCategory().isPubliclyReadable()) {
      throw ApiException.notFound("file.notFound");
    }
    return toContent(file);
  }

  /** Returns a file to its owner or to the main administrator. */
  @Transactional(readOnly = true)
  public StoredFileContent loadForUser(UUID id, AuthenticatedUser user) {
    StoredFile file = find(id);
    boolean allowed = file.getCategory().isPubliclyReadable()
        || file.getOwnerId().equals(user.id())
        || user.hasRole(Role.ADMIN);
    if (!allowed) {
      throw ApiException.forbidden("error.forbidden");
    }
    return toContent(file);
  }

  /**
   * Checks that every file exists, belongs to the user and has the expected category. Used when
   * an application form refers to files uploaded earlier.
   */
  @Transactional(readOnly = true)
  public void requireOwnedFiles(long ownerId, FileCategory category, Collection<UUID> ids) {
    for (UUID id : ids) {
      StoredFile file = find(id);
      if (!file.getOwnerId().equals(ownerId) || file.getCategory() != category) {
        throw ApiException.badRequest("file.invalidReference");
      }
    }
  }

  private StoredFile find(UUID id) {
    return repository.findById(id).orElseThrow(() -> ApiException.notFound("file.notFound"));
  }

  private StoredFileContent toContent(StoredFile file) {
    Resource resource = new PathResource(rootDirectory.resolve(file.getStoragePath()));
    return new StoredFileContent(resource, file.getContentType(), file.getOriginalName());
  }

  /** File bytes together with what the browser needs to show them. */
  public record StoredFileContent(Resource resource, String contentType, String fileName) {
  }
}
