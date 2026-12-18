package com.cleango.common.storage;

import java.util.Set;

/** What an uploaded file is for; it decides who may read the file and which formats fit. */
public enum FileCategory {
  /** Profile photo of a cleaner, shown to clients. */
  AVATAR(true, Set.of("image/jpeg", "image/png", "image/webp")),
  /** ID card photos and the selfie with the card. Seen by the owner and the main admin only. */
  IDENTITY_DOCUMENT(false, Set.of("image/jpeg", "image/png", "image/webp")),
  /** Registration certificate, license and other company papers. */
  COMPANY_DOCUMENT(false, Set.of("image/jpeg", "image/png", "image/webp", "application/pdf"));

  private final boolean publiclyReadable;
  private final Set<String> allowedContentTypes;

  FileCategory(boolean publiclyReadable, Set<String> allowedContentTypes) {
    this.publiclyReadable = publiclyReadable;
    this.allowedContentTypes = allowedContentTypes;
  }

  public boolean isPubliclyReadable() {
    return publiclyReadable;
  }

  public boolean accepts(String contentType) {
    return contentType != null && allowedContentTypes.contains(contentType);
  }
}
