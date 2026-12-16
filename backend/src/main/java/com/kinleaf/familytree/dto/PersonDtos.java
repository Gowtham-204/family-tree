package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.model.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class PersonDtos {
    private PersonDtos() {}

    public record PersonRequest(
            @NotBlank(message = "Name is required")
            @Size(min = 1, max = 120, message = "Name must be between 1 and 120 characters")
            String originalName,

            Map<String, String> localizedNames,

            @NotNull(message = "Gender is required")
            Gender gender,

            @PastOrPresent(message = "Date of birth cannot be in the future")
            LocalDate dateOfBirth,

            @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
            String notes
    ) {}

    public record AddRelativeRequest(
            @NotNull(message = "Anchor person ID is required")
            Long anchorPersonId,

            @NotBlank(message = "Relation role is required")
            String relationRole,

            Long existingRelativeId,

            Long viaPersonId,

            @Size(max = 120)
            String originalName,

            Map<String, String> localizedNames,

            Gender gender,

            @PastOrPresent(message = "Date of birth cannot be in the future")
            LocalDate dateOfBirth,

            @Size(max = 2000)
            String notes
    ) {}

    public record PersonResponse(
            Long id,
            Long treeId,
            String originalName,
            Map<String, String> localizedNames,
            Gender gender,
            LocalDate dateOfBirth,
            boolean hasPhoto,
            String photoUrl,
            String notes,
            Long createdByUserId,
            boolean canDirectEdit,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record PersonSaveResult(
            boolean pendingApproval,
            String message,
            PersonResponse person,
            EditProposalDtos.EditProposalResponse proposal
    ) {}
}
