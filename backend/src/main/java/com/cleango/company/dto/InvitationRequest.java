package com.cleango.company.dto;

import jakarta.validation.constraints.NotBlank;

/** Invitation by the phone or e-mail of a registered user. */
public record InvitationRequest(@NotBlank String login) {
}
