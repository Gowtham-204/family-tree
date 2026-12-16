package com.kinleaf.familytree.service;

import com.kinleaf.familytree.dto.RelationshipDtos;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.exception.ConflictException;
import com.kinleaf.familytree.exception.ForbiddenException;
import com.kinleaf.familytree.exception.NotFoundException;
import com.kinleaf.familytree.model.Person;
import com.kinleaf.familytree.model.RelationType;
import com.kinleaf.familytree.model.Relationship;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.RelationshipRepository;
import com.kinleaf.familytree.security.TreeAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RelationshipService {

    private final RelationshipRepository relationshipRepository;
    private final TreeAccessService treeAccessService;
    private final AuditService auditService;

    public RelationshipService(RelationshipRepository relationshipRepository,
                               TreeAccessService treeAccessService,
                               AuditService auditService) {
        this.relationshipRepository = relationshipRepository;
        this.treeAccessService = treeAccessService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<RelationshipDtos.RelationshipResponse> listForTree(Long treeId) {
        return relationshipRepository.findAllByTreeIdOrderByCreatedAtAsc(treeId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<RelationshipDtos.RelationshipResponse> createByRole(
            Long treeId,
            Long anchorPersonId,
            Long targetPersonId,
            String relationRole,
            Long viaPersonId,
            User actor,
            HttpServletRequest httpReq) {

        treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        Person anchor = treeAccessService.requirePersonInTree(treeId, anchorPersonId);
        Person target = treeAccessService.requirePersonInTree(treeId, targetPersonId);

        if (anchor.getId().equals(target.getId())) {
            throw new BadRequestException("A person cannot have a family relationship with themselves.");
        }

        String role = relationRole == null ? "" : relationRole.trim().toUpperCase(Locale.ROOT);
        List<Relationship> created = new ArrayList<>();

        switch (role) {
            case "FATHER", "MOTHER" -> created.add(saveDirected(treeId, target.getId(), anchor.getId(), RelationType.PARENT_CHILD, actor.getId()));
            case "SON", "DAUGHTER" -> created.add(saveDirected(treeId, anchor.getId(), target.getId(), RelationType.PARENT_CHILD, actor.getId()));
            case "SPOUSE" -> created.add(saveUndirected(treeId, anchor.getId(), target.getId(), RelationType.SPOUSE, actor.getId()));
            case "BROTHER", "SISTER" -> created.addAll(linkSibling(treeId, anchor.getId(), target.getId(), actor.getId()));
            case "GRANDFATHER", "GRANDMOTHER" -> {
                if (viaPersonId != null) {
                    requireIsParent(treeId, viaPersonId, anchor.getId());
                    created.add(saveDirected(treeId, target.getId(), viaPersonId, RelationType.PARENT_CHILD, actor.getId()));
                } else {
                    created.add(saveDirected(treeId, target.getId(), anchor.getId(), RelationType.GRANDPARENT_CHILD, actor.getId()));
                }
            }
            case "GRANDSON", "GRANDDAUGHTER" -> {
                if (viaPersonId != null) {
                    requireIsParent(treeId, anchor.getId(), viaPersonId);
                    created.add(saveDirected(treeId, viaPersonId, target.getId(), RelationType.PARENT_CHILD, actor.getId()));
                } else {
                    created.add(saveDirected(treeId, anchor.getId(), target.getId(), RelationType.GRANDPARENT_CHILD, actor.getId()));
                }
            }
            case "UNCLE", "AUNT" -> {
                if (viaPersonId != null) {
                    requireIsParent(treeId, viaPersonId, anchor.getId());
                    created.addAll(linkSibling(treeId, viaPersonId, target.getId(), actor.getId()));
                } else {
                    created.add(saveDirected(treeId, target.getId(), anchor.getId(), RelationType.UNCLE_AUNT, actor.getId()));
                }
            }
            case "NEPHEW", "NIECE" -> {
                if (viaPersonId != null) {
                    created.add(saveDirected(treeId, viaPersonId, target.getId(), RelationType.PARENT_CHILD, actor.getId()));
                } else {
                    created.add(saveDirected(treeId, anchor.getId(), target.getId(), RelationType.UNCLE_AUNT, actor.getId()));
                }
            }
            case "COUSIN" -> created.add(saveUndirected(treeId, anchor.getId(), target.getId(), RelationType.COUSIN, actor.getId()));
            default -> throw new BadRequestException("Unsupported relationship role: " + role);
        }

        auditService.log(treeId, actor.getId(), actor.getEmail(), "RELATIONSHIP_CREATED", "RELATIONSHIP",
                created.isEmpty() ? "" : String.valueOf(created.get(0).getId()),
                "Linked " + anchor.getOriginalName() + " and " + target.getOriginalName() + " as " + role, httpReq);

        return created.stream().map(this::toResponse).toList();
    }

    @Transactional
    public void deleteRelationship(Long treeId, Long relationshipId, User actor, HttpServletRequest httpReq) {
        TreeMember member = treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        Relationship rel = relationshipRepository.findByIdAndTreeId(relationshipId, treeId)
                .orElseThrow(() -> new NotFoundException("Relationship not found."));

        if (member.getRole() == TreeRole.EDITOR && !rel.getCreatedByUserId().equals(actor.getId())) {
            throw new ForbiddenException("Editors can only remove relationships they added.");
        }

        relationshipRepository.delete(rel);
        auditService.log(treeId, actor.getId(), actor.getEmail(), "RELATIONSHIP_DELETED", "RELATIONSHIP",
                String.valueOf(relationshipId), "Removed relationship " + rel.getRelationType(), httpReq);
    }

    private List<Relationship> linkSibling(Long treeId, Long anchorId, Long targetId, Long actorUserId) {
        List<Relationship> anchorParents = relationshipRepository
                .findByTreeIdAndPersonBIdAndRelationType(treeId, anchorId, RelationType.PARENT_CHILD);

        if (anchorParents.isEmpty()) {
            return List.of(saveUndirected(treeId, anchorId, targetId, RelationType.SIBLING, actorUserId));
        }

        List<Relationship> added = new ArrayList<>();
        for (Relationship parentEdge : anchorParents) {
            Long parentId = parentEdge.getPersonAId();
            if (!relationshipRepository.existsByTreeIdAndPersonAIdAndPersonBIdAndRelationType(
                    treeId, parentId, targetId, RelationType.PARENT_CHILD)) {
                added.add(saveDirected(treeId, parentId, targetId, RelationType.PARENT_CHILD, actorUserId));
            }
        }
        if (added.isEmpty()) {
            throw new ConflictException("These two people are already connected as siblings.");
        }
        return added;
    }

    private void requireIsParent(Long treeId, Long parentId, Long childId) {
        boolean isParent = relationshipRepository.existsByTreeIdAndPersonAIdAndPersonBIdAndRelationType(
                treeId, parentId, childId, RelationType.PARENT_CHILD);
        if (!isParent) {
            throw new BadRequestException("Selected intermediate person is not a parent of the anchor person.");
        }
    }

    private Relationship saveDirected(Long treeId, Long fromId, Long toId, RelationType type, Long actorUserId) {
        if (fromId.equals(toId)) {
            throw new BadRequestException("A person cannot be linked to themselves.");
        }
        List<Relationship> all = relationshipRepository.findAllByTreeIdOrderByCreatedAtAsc(treeId);

        for (Relationship existing : all) {
            if (existing.getRelationType() == type
                    && existing.getPersonAId().equals(fromId)
                    && existing.getPersonBId().equals(toId)) {
                throw new ConflictException("This relationship already exists.");
            }
            if (existing.getRelationType() == type
                    && existing.getPersonAId().equals(toId)
                    && existing.getPersonBId().equals(fromId)) {
                throw new BadRequestException("This relationship would create circular ancestry.");
            }
            if ((existing.getRelationType() == RelationType.SPOUSE
                    || existing.getRelationType() == RelationType.SIBLING
                    || existing.getRelationType() == RelationType.COUSIN)
                    && involvesPair(existing, fromId, toId)) {
                throw new BadRequestException("Cannot add generational relationship between people already linked as spouse, sibling, or cousin.");
            }
        }

        if (type == RelationType.PARENT_CHILD) {
            long parentCount = all.stream()
                    .filter(r -> r.getRelationType() == RelationType.PARENT_CHILD && r.getPersonBId().equals(toId))
                    .count();
            if (parentCount >= 2) {
                throw new BadRequestException("A person cannot have more than two direct parents.");
            }
        }

        // Cycle prevention: toId must not be an ancestor/older-generation link of fromId
        if (wouldCreateGenerationalCycle(all, fromId, toId)) {
            throw new BadRequestException("This relationship would create circular ancestry.");
        }

        Relationship rel = new Relationship();
        rel.setTreeId(treeId);
        rel.setPersonAId(fromId);
        rel.setPersonBId(toId);
        rel.setRelationType(type);
        rel.setCreatedByUserId(actorUserId);
        return relationshipRepository.save(rel);
    }

    private Relationship saveUndirected(Long treeId, Long id1, Long id2, RelationType type, Long actorUserId) {
        if (id1.equals(id2)) {
            throw new BadRequestException("A person cannot be linked to themselves.");
        }
        Long minId = Math.min(id1, id2);
        Long maxId = Math.max(id1, id2);
        List<Relationship> all = relationshipRepository.findAllByTreeIdOrderByCreatedAtAsc(treeId);

        for (Relationship existing : all) {
            if (existing.getRelationType() == type && involvesPair(existing, minId, maxId)) {
                throw new ConflictException("This relationship already exists.");
            }
            if (type == RelationType.SPOUSE && existing.getRelationType() == RelationType.SIBLING
                    && involvesPair(existing, minId, maxId)) {
                throw new BadRequestException("Siblings cannot be linked as spouses.");
            }
            if (type == RelationType.SIBLING && existing.getRelationType() == RelationType.SPOUSE
                    && involvesPair(existing, minId, maxId)) {
                throw new BadRequestException("Spouses cannot be linked as siblings.");
            }
        }

        if (isGenerationalAncestor(all, minId, maxId) || isGenerationalAncestor(all, maxId, minId)) {
            throw new BadRequestException("Direct ancestors and descendants cannot be linked as spouse, sibling, or cousin.");
        }

        Relationship rel = new Relationship();
        rel.setTreeId(treeId);
        rel.setPersonAId(minId);
        rel.setPersonBId(maxId);
        rel.setRelationType(type);
        rel.setCreatedByUserId(actorUserId);
        return relationshipRepository.save(rel);
    }

    private boolean wouldCreateGenerationalCycle(List<Relationship> all, Long proposedOlder, Long proposedYounger) {
        // Check if proposedOlder is already a descendant (or sibling of a descendant) of proposedYounger
        return isGenerationalAncestor(all, proposedYounger, proposedOlder);
    }

    private boolean isGenerationalAncestor(List<Relationship> all, Long startOlder, Long targetYounger) {
        Map<Long, List<Long>> down = new HashMap<>();
        Map<Long, List<Long>> siblings = new HashMap<>();

        for (Relationship r : all) {
            if (r.getRelationType() == RelationType.PARENT_CHILD
                    || r.getRelationType() == RelationType.GRANDPARENT_CHILD
                    || r.getRelationType() == RelationType.UNCLE_AUNT) {
                down.computeIfAbsent(r.getPersonAId(), k -> new ArrayList<>()).add(r.getPersonBId());
            } else if (r.getRelationType() == RelationType.SIBLING) {
                siblings.computeIfAbsent(r.getPersonAId(), k -> new ArrayList<>()).add(r.getPersonBId());
                siblings.computeIfAbsent(r.getPersonBId(), k -> new ArrayList<>()).add(r.getPersonAId());
            }
        }

        // BFS from startOlder following downward edges (and siblings of startOlder for sibling-descendant conflicts)
        Set<Long> visited = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(startOlder);
        visited.add(startOlder);
        for (Long sib : siblings.getOrDefault(startOlder, List.of())) {
            if (visited.add(sib)) {
                queue.add(sib);
            }
        }

        while (!queue.isEmpty()) {
            Long curr = queue.poll();
            for (Long child : down.getOrDefault(curr, List.of())) {
                if (child.equals(targetYounger)) {
                    return true;
                }
                if (visited.add(child)) {
                    queue.add(child);
                }
                for (Long childSib : siblings.getOrDefault(child, List.of())) {
                    if (childSib.equals(targetYounger)) {
                        return true;
                    }
                    if (visited.add(childSib)) {
                        queue.add(childSib);
                    }
                }
            }
        }
        return false;
    }

    private boolean involvesPair(Relationship r, Long id1, Long id2) {
        return (r.getPersonAId().equals(id1) && r.getPersonBId().equals(id2))
                || (r.getPersonAId().equals(id2) && r.getPersonBId().equals(id1));
    }

    public RelationshipDtos.RelationshipResponse toResponse(Relationship r) {
        return new RelationshipDtos.RelationshipResponse(
                r.getId(),
                r.getTreeId(),
                r.getPersonAId(),
                r.getPersonBId(),
                r.getRelationType(),
                r.getCreatedByUserId(),
                r.getCreatedAt()
        );
    }
}
