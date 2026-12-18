package com.cleango.common.storage;

import com.cleango.common.security.AuthenticatedUser;
import com.cleango.common.storage.FileStorageService.StoredFileContent;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Upload and download of photos and documents. */
@Tag(name = "Файлы")
@RestController
@RequestMapping("/api/files")
public class FileController {

  private final FileStorageService storage;

  public FileController(FileStorageService storage) {
    this.storage = storage;
  }

  /** Result of an upload: the id to put into an application form. */
  public record UploadedFile(UUID id, String name, String contentType, long size) {
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public UploadedFile upload(
      @AuthenticationPrincipal AuthenticatedUser user,
      @RequestParam FileCategory category,
      @RequestPart("file") MultipartFile file) {
    StoredFile stored = storage.store(user.id(), category, file);
    return new UploadedFile(stored.getId(), stored.getOriginalName(), stored.getContentType(),
        stored.getSizeBytes());
  }

  @GetMapping("/public/{id}")
  public ResponseEntity<Resource> downloadPublic(@PathVariable UUID id) {
    return toResponse(storage.loadPublic(id));
  }

  @GetMapping("/{id}")
  public ResponseEntity<Resource> download(
      @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
    return toResponse(storage.loadForUser(id, user));
  }

  private ResponseEntity<Resource> toResponse(StoredFileContent content) {
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(content.contentType()))
        .header(HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.inline().filename(content.fileName()).build().toString())
        .body(content.resource());
  }
}
