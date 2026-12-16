package com.kinleaf.familytree.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "relationships", uniqueConstraints = {
    @UniqueConstraint(name = "uq_relationship", columnNames = {"tree_id", "person_a_id", "person_b_id", "relation_type"})
})
public class Relationship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tree_id", nullable = false)
    private Long treeId;

    @Column(name = "person_a_id", nullable = false)
    private Long personAId;

    @Column(name = "person_b_id", nullable = false)
    private Long personBId;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", nullable = false, length = 30)
    private RelationType relationType;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getTreeId() { return treeId; }
    public void setTreeId(Long treeId) { this.treeId = treeId; }
    public Long getPersonAId() { return personAId; }
    public void setPersonAId(Long personAId) { this.personAId = personAId; }
    public Long getPersonBId() { return personBId; }
    public void setPersonBId(Long personBId) { this.personBId = personBId; }
    public RelationType getRelationType() { return relationType; }
    public void setRelationType(RelationType relationType) { this.relationType = relationType; }
    public Long getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
    public Instant getCreatedAt() { return createdAt; }
}
