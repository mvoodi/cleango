package com.cleango.cleaner.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Two-step questionnaire "Хочешь стать клинером?". Step 1 is about the person, step 2 is the
 * passport: only the PIN and three photos, no manual passport fields.
 */
public record CleanerApplicationRequest(
    @NotNull @Past LocalDate birthDate,
    @NotNull UUID photoFileId,
    @NotBlank @Size(max = 100) String district,
    @NotEmpty Set<Long> serviceTypeIds,
    @Min(0) @Max(50) int experienceYears,
    @NotBlank @Size(max = 255) String schedule,
    @Size(max = 1000) String about,
    @NotBlank @Pattern(regexp = "[12]\\d{13}", message = "{cleaner.pinFormat}")
    String personalIdNumber,
    @NotNull UUID idCardFrontFileId,
    @NotNull UUID idCardBackFileId,
    @NotNull UUID selfieFileId) {
}
