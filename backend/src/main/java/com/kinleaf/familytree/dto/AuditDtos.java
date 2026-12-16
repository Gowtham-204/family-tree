package com.kinleaf.familytree.dto;

import java.time.Instant;

public final class AuditDtos {
    private AuditDtos() {}

    public record AuditLogResponse(
            Long id,
            Long treeId,
            Long actorUserId,
            String actorEmail,
            String action,
            String targetType,
            String targetId,
            String details,
            Instant createdAt
    ) {}
}
