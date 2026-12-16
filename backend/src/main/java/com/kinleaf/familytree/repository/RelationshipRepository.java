package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.RelationType;
import com.kinleaf.familytree.model.Relationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RelationshipRepository extends JpaRepository<Relationship, Long> {
    List<Relationship> findAllByTreeIdOrderByCreatedAtAsc(Long treeId);
    Optional<Relationship> findByIdAndTreeId(Long id, Long treeId);
    boolean existsByTreeIdAndPersonAIdAndPersonBIdAndRelationType(Long treeId, Long personAId, Long personBId, RelationType relationType);

    @Query("SELECT COUNT(r) > 0 FROM Relationship r WHERE r.treeId = :treeId AND r.relationType = :type AND ((r.personAId = :a AND r.personBId = :b) OR (r.personAId = :b AND r.personBId = :a))")
    boolean existsUndirected(@Param("treeId") Long treeId, @Param("a") Long a, @Param("b") Long b, @Param("type") RelationType type);

    @Query("SELECT r FROM Relationship r WHERE r.treeId = :treeId AND r.personBId = :childId AND r.relationType = :type")
    List<Relationship> findByTreeIdAndPersonBIdAndRelationType(@Param("treeId") Long treeId, @Param("childId") Long childId, @Param("type") RelationType type);

    @Modifying
    @Query("DELETE FROM Relationship r WHERE r.treeId = :treeId AND (r.personAId = :personId OR r.personBId = :personId)")
    void deleteAllInvolvingPerson(@Param("treeId") Long treeId, @Param("personId") Long personId);
}
