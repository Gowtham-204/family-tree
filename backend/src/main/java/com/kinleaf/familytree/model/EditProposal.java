package com.kinleaf.familytree.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "edit_proposals")
public class EditProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tree_id", nullable = false)
    private Long treeId;

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Column(name = "proposed_by_user_id", nullable = false)
    private Long proposedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProposalStatus status = ProposalStatus.PENDING;

    @Column(name = "proposed_changes_json", nullable = false, columnDefinition = "TEXT")
    private String proposedChangesJson;

    @Column(name = "reviewer_user_id")
    private Long reviewerUserId;

    @Column(name = "review_note", length = 300)
    private String reviewNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getTreeId() { return treeId; }
    public void setTreeId(Long treeId) { this.treeId = treeId; }
    public Long getPersonId() { return personId; }
    public void setPersonId(Long personId) { this.personId = personId; }
    public Long getProposedByUserId() { return proposedByUserId; }
    public void setProposedByUserId(Long proposedByUserId) { this.proposedByUserId = proposedByUserId; }
    public ProposalStatus getStatus() { return status; }
    public void setStatus(ProposalStatus status) { this.status = status; }
    public String getProposedChangesJson() { return proposedChangesJson; }
    public void setProposedChangesJson(String proposedChangesJson) { this.proposedChangesJson = proposedChangesJson; }
    public Long getReviewerUserId() { return reviewerUserId; }
    public void setReviewerUserId(Long reviewerUserId) { this.reviewerUserId = reviewerUserId; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
}
