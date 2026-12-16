package com.kinleaf.familytree.service;

import com.kinleaf.familytree.dto.TreeDtos;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.model.FamilyTree;
import com.kinleaf.familytree.model.ProposalStatus;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.EditProposalRepository;
import com.kinleaf.familytree.repository.FamilyTreeRepository;
import com.kinleaf.familytree.repository.PersonRepository;
import com.kinleaf.familytree.repository.TreeMemberRepository;
import com.kinleaf.familytree.security.InputSanitizer;
import com.kinleaf.familytree.security.TreeAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TreeService {

    private final FamilyTreeRepository familyTreeRepository;
    private final TreeMemberRepository treeMemberRepository;
    private final PersonRepository personRepository;
    private final EditProposalRepository editProposalRepository;
    private final TreeAccessService treeAccessService;
    private final PersonService personService;
    private final RelationshipService relationshipService;
    private final AuditService auditService;

    public TreeService(FamilyTreeRepository familyTreeRepository,
                       TreeMemberRepository treeMemberRepository,
                       PersonRepository personRepository,
                       EditProposalRepository editProposalRepository,
                       TreeAccessService treeAccessService,
                       PersonService personService,
                       RelationshipService relationshipService,
                       AuditService auditService) {
        this.familyTreeRepository = familyTreeRepository;
        this.treeMemberRepository = treeMemberRepository;
        this.personRepository = personRepository;
        this.editProposalRepository = editProposalRepository;
        this.treeAccessService = treeAccessService;
        this.personService = personService;
        this.relationshipService = relationshipService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<TreeDtos.TreeSummaryResponse> listMyTrees(Long userId) {
        return treeMemberRepository.findAllByUserIdWithTree(userId).stream()
                .map(tm -> {
                    FamilyTree t = tm.getTree();
                    long members = treeMemberRepository.countByTreeId(t.getId());
                    long people = personRepository.countByTreeId(t.getId());
                    long pending = tm.getRole() == TreeRole.OWNER
                            ? editProposalRepository.countByTreeIdAndStatus(t.getId(), ProposalStatus.PENDING)
                            : 0;
                    return new TreeDtos.TreeSummaryResponse(
                            t.getId(), t.getName(), t.getDescription(), tm.getRole(),
                            members, people, pending, t.getCreatedAt()
                    );
                })
                .toList();
    }

    @Transactional
    public TreeDtos.TreeSummaryResponse createTree(TreeDtos.CreateTreeRequest req, User actor, HttpServletRequest httpReq) {
        String cleanName = InputSanitizer.cleanSingleLine(req.name(), 120);
        if (cleanName == null || cleanName.length() < 2) {
            throw new BadRequestException("Tree name must be at least 2 characters.");
        }

        FamilyTree tree = new FamilyTree();
        tree.setName(cleanName);
        tree.setDescription(InputSanitizer.cleanText(req.description(), 500));
        tree.setCreatedByUserId(actor.getId());
        tree = familyTreeRepository.save(tree);

        TreeMember ownerMember = new TreeMember();
        ownerMember.setTree(tree);
        ownerMember.setUser(actor);
        ownerMember.setRole(TreeRole.OWNER);
        treeMemberRepository.save(ownerMember);

        auditService.log(tree.getId(), actor.getId(), actor.getEmail(), "TREE_CREATED", "FAMILY_TREE",
                String.valueOf(tree.getId()), "Created family tree \"" + tree.getName() + "\"", httpReq);

        return new TreeDtos.TreeSummaryResponse(
                tree.getId(), tree.getName(), tree.getDescription(), TreeRole.OWNER,
                1, 0, 0, tree.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public TreeDtos.TreeDetailResponse getTreeDetail(Long treeId, Long actorUserId) {
        TreeMember member = treeAccessService.requireMember(treeId, actorUserId);
        FamilyTree tree = treeAccessService.requireTreeExists(treeId);
        long pending = member.getRole() == TreeRole.OWNER
                ? editProposalRepository.countByTreeIdAndStatus(treeId, ProposalStatus.PENDING)
                : 0;

        return new TreeDtos.TreeDetailResponse(
                tree.getId(),
                tree.getName(),
                tree.getDescription(),
                member.getRole(),
                member.getLinkedPersonId(),
                pending,
                personService.listPeople(treeId, member),
                relationshipService.listForTree(treeId),
                tree.getCreatedAt()
        );
    }

    @Transactional
    public TreeDtos.TreeSummaryResponse updateTree(Long treeId, TreeDtos.UpdateTreeRequest req,
                                                   User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        FamilyTree tree = treeAccessService.requireTreeExists(treeId);
        String cleanName = InputSanitizer.cleanSingleLine(req.name(), 120);
        if (cleanName == null || cleanName.length() < 2) {
            throw new BadRequestException("Tree name must be at least 2 characters.");
        }
        tree.setName(cleanName);
        tree.setDescription(InputSanitizer.cleanText(req.description(), 500));
        tree = familyTreeRepository.save(tree);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "TREE_UPDATED", "FAMILY_TREE",
                String.valueOf(treeId), "Updated family tree details", httpReq);

        return new TreeDtos.TreeSummaryResponse(
                tree.getId(), tree.getName(), tree.getDescription(), TreeRole.OWNER,
                treeMemberRepository.countByTreeId(treeId),
                personRepository.countByTreeId(treeId),
                editProposalRepository.countByTreeIdAndStatus(treeId, ProposalStatus.PENDING),
                tree.getCreatedAt()
        );
    }

    @Transactional
    public void deleteTree(Long treeId, User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        FamilyTree tree = treeAccessService.requireTreeExists(treeId);
        String name = tree.getName();
        familyTreeRepository.delete(tree);
        auditService.log(null, actor.getId(), actor.getEmail(), "TREE_DELETED", "FAMILY_TREE",
                String.valueOf(treeId), "Deleted family tree \"" + name + "\"", httpReq);
    }
}
