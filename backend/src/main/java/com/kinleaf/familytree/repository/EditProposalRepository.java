package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.EditProposal;
import com.kinleaf.familytree.model.ProposalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EditProposalRepository extends JpaRepository<EditProposal, Long> {
    List<EditProposal> findAllByTreeIdOrderByCreatedAtDesc(Long treeId);
    List<EditProposal> findAllByTreeIdAndStatusOrderByCreatedAtDesc(Long treeId, ProposalStatus status);
    Optional<EditProposal> findByIdAndTreeId(Long id, Long treeId);
    long countByTreeIdAndStatus(Long treeId, ProposalStatus status);
}
