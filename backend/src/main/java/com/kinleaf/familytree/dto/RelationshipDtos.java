package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.model.RelationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class RelationshipDtos {
    private RelationshipDtos() {}

    public record CreateRelationshipRequest(
            @NotNull(message = "First person ID is required")
            Long anchorPersonId,

            @NotNull(message = "Target person ID is required")
            Long targetPersonId,

            @NotBlank(message = "Relation role is required")
            String relationRole,

            Long viaPersonId
    ) {}

    public record RelationshipResponse(
            Long id,
            Long treeId,
            Long personAId,
            Long personBId,
            RelationType relationType,
            Long createdByUserId,
            Instant createdAt
    ) {}
}
