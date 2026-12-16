package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findAllByTreeIdOrderByCreatedAtDesc(Long treeId, Pageable pageable);
}
