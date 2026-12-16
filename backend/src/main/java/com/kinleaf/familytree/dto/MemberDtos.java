package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.model.TreeRole;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class MemberDtos {
    private MemberDtos() {}

    public record MemberResponse(
            Long memberId,
            Long userId,
            String fullName,
            String email,
            TreeRole role,
            Long linkedPersonId,
            Instant joinedAt
    ) {}

    public record UpdateMemberRoleRequest(
            @NotNull(message = "Role is required")
            TreeRole role
    ) {}

    public record LinkSelfPersonRequest(
            Long personId
    ) {}
}
