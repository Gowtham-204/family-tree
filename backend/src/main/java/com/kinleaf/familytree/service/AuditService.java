package com.kinleaf.familytree.service;

import com.kinleaf.familytree.dto.AuditDtos;
import com.kinleaf.familytree.model.AuditLog;
import com.kinleaf.familytree.repository.AuditLogRepository;
import com.kinleaf.familytree.security.InputSanitizer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(Long treeId, Long actorUserId, String actorEmail, String action,
                    String targetType, String targetId, String details, HttpServletRequest request) {
        AuditLog entry = new AuditLog();
        entry.setTreeId(treeId);
        entry.setActorUserId(actorUserId);
        entry.setActorEmail(InputSanitizer.cleanSingleLine(actorEmail, 254));
        entry.setAction(InputSanitizer.cleanSingleLine(action, 60));
        entry.setTargetType(InputSanitizer.cleanSingleLine(targetType, 60));
        entry.setTargetId(InputSanitizer.cleanSingleLine(targetId, 64));
        entry.setDetails(InputSanitizer.cleanSingleLine(details, 500));
        entry.setIpAddress(request != null ? InputSanitizer.cleanSingleLine(request.getRemoteAddr(), 64) : null);
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditDtos.AuditLogResponse> getTreeAuditLogs(Long treeId) {
        return auditLogRepository.findAllByTreeIdOrderByCreatedAtDesc(treeId, PageRequest.of(0, 100))
                .stream()
                .map(a -> new AuditDtos.AuditLogResponse(
                        a.getId(),
                        a.getTreeId(),
                        a.getActorUserId(),
                        a.getActorEmail(),
                        a.getAction(),
                        a.getTargetType(),
                        a.getTargetId(),
                        a.getDetails(),
                        a.getCreatedAt()
                ))
                .toList();
    }
}
