package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.model.Gender;
import com.kinleaf.familytree.model.ProposalStatus;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class EditProposalDtos {
    private EditProposalDtos() {}

    public record ProposedChanges(
            String originalName,
            Map<String, String> localizedNames,
            Gender gender,
            LocalDate dateOfBirth,
            String notes
    ) {}

    public record EditProposalResponse(
            Long id,
            Long treeId,
            Long personId,
            String currentPersonName,
            Long proposedByUserId,
            String proposedByName,
            ProposalStatus status,
            ProposedChanges proposedChanges,
            String reviewNote,
            Instant createdAt,
            Instant reviewedAt
    ) {}

    public record ReviewProposalRequest(
            @Size(max = 300)
            String reviewNote
    ) {}
}
