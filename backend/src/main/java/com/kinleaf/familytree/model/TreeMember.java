package com.kinleaf.familytree.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tree_members", uniqueConstraints = {
    @UniqueConstraint(name = "uq_tree_member", columnNames = {"tree_id", "user_id"})
})
public class TreeMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tree_id", nullable = false)
    private FamilyTree tree;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private TreeRole role;

    @Column(name = "linked_person_id")
    private Long linkedPersonId;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @PrePersist
    void onCreate() {
        this.joinedAt = Instant.now();
    }

    public Long getId() { return id; }
    public FamilyTree getTree() { return tree; }
    public void setTree(FamilyTree tree) { this.tree = tree; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public TreeRole getRole() { return role; }
    public void setRole(TreeRole role) { this.role = role; }
    public Long getLinkedPersonId() { return linkedPersonId; }
    public void setLinkedPersonId(Long linkedPersonId) { this.linkedPersonId = linkedPersonId; }
    public Instant getJoinedAt() { return joinedAt; }
}
