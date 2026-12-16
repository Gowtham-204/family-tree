package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.model.TreeRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class TreeDtos {
    private TreeDtos() {}

    public record CreateTreeRequest(
            @NotBlank(message = "Tree name is required")
            @Size(min = 2, max = 120, message = "Tree name must be between 2 and 120 characters")
            String name,

            @Size(max = 500, message = "Description cannot exceed 500 characters")
            String description
    ) {}

    public record UpdateTreeRequest(
            @NotBlank(message = "Tree name is required")
            @Size(min = 2, max = 120)
            String name,

            @Size(max = 500)
            String description
    ) {}

    public record TreeSummaryResponse(
            Long id,
            String name,
            String description,
            TreeRole myRole,
            long memberCount,
            long personCount,
            long pendingProposalsCount,
            Instant createdAt
    ) {}

    public record TreeDetailResponse(
            Long id,
            String name,
            String description,
            TreeRole myRole,
            Long myLinkedPersonId,
            long pendingProposalsCount,
            List<PersonDtos.PersonResponse> people,
            List<RelationshipDtos.RelationshipResponse> relationships,
            Instant createdAt
    ) {}
}
