package com.cleango.company.dto;

import com.cleango.company.domain.InvitationStatus;
import java.time.Instant;

/** An invitation to a company's staff. */
public record InvitationResponse(
    Long id,
    Long companyId,
    String companyName,
    Long userId,
    String userName,
    InvitationStatus status,
    Instant createdAt) {
}
