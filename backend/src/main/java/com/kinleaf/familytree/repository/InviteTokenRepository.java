package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.InviteToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InviteTokenRepository extends JpaRepository<InviteToken, Long> {
    Optional<InviteToken> findByTokenHash(String tokenHash);
    Optional<InviteToken> findByIdAndTreeId(Long id, Long treeId);
    List<InviteToken> findAllByTreeIdOrderByCreatedAtDesc(Long treeId);
}
