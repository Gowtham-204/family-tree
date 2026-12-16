package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.AuditDtos;
import com.kinleaf.familytree.security.TreeAccessService;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.AuditService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trees/{treeId}/audit-logs")
public class AuditController {

    private final AuditService auditService;
    private final TreeAccessService treeAccessService;

    public AuditController(AuditService auditService, TreeAccessService treeAccessService) {
        this.auditService = auditService;
        this.treeAccessService = treeAccessService;
    }

    @GetMapping
    public List<AuditDtos.AuditLogResponse> listAuditLogs(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        treeAccessService.requireOwner(treeId, principal.getId());
        return auditService.getTreeAuditLogs(treeId);
    }
}
