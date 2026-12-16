package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.model.TreeRole;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class InviteDtos {
    private InviteDtos() {}

    public record CreateInviteRequest(
            @NotNull(message = "Role is required")
            TreeRole role,

            @Min(value = 1, message = "Expiry must be at least 1 hour")
            @Max(value = 720, message = "Expiry cannot exceed 720 hours (30 days)")
            int expiresInHours,

            @Size(max = 100, message = "Label cannot exceed 100 characters")
            String label
    ) {}

    public record CreatedInviteResponse(
            Long id,
            Long treeId,
            TreeRole role,
            String label,
            Instant expiresAt,
            String inviteUrl,
            Instant createdAt
    ) {}

    public record InviteSummaryResponse(
            Long id,
            Long treeId,
            TreeRole role,
            String label,
            Instant expiresAt,
            boolean revoked,
            int useCount,
            Instant createdAt
    ) {}

    public record AcceptInviteRequest(
            @NotBlank(message = "Invite token is required")
            @Size(min = 16, max = 128)
            String token
    ) {}

    public record AcceptInviteResponse(
            Long treeId,
            String treeName,
            TreeRole assignedRole,
            String message
    ) {}
}
