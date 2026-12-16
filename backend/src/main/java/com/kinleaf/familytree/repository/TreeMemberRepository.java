package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface TreeMemberRepository extends JpaRepository<TreeMember, Long> {
    Optional<TreeMember> findByTreeIdAndUserId(Long treeId, Long userId);

    @Query("SELECT tm FROM TreeMember tm JOIN FETCH tm.tree WHERE tm.user.id = :userId ORDER BY tm.joinedAt DESC")
    List<TreeMember> findAllByUserIdWithTree(@Param("userId") Long userId);

    @Query("SELECT tm FROM TreeMember tm JOIN FETCH tm.user WHERE tm.tree.id = :treeId ORDER BY tm.joinedAt ASC")
    List<TreeMember> findAllByTreeIdWithUser(@Param("treeId") Long treeId);

    long countByTreeIdAndRole(Long treeId, TreeRole role);
    long countByTreeId(Long treeId);
}
