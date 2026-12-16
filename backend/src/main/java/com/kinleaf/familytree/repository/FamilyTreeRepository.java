package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.FamilyTree;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FamilyTreeRepository extends JpaRepository<FamilyTree, Long> {
}
