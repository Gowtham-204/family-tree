package com.kinleaf.familytree.service;

import com.kinleaf.familytree.dto.MemberDtos;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.exception.NotFoundException;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.TreeMemberRepository;
import com.kinleaf.familytree.security.TreeAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemberService {

    private final TreeMemberRepository treeMemberRepository;
    private final TreeAccessService treeAccessService;
    private final AuditService auditService;

    public MemberService(TreeMemberRepository treeMemberRepository,
                         TreeAccessService treeAccessService,
                         AuditService auditService) {
        this.treeMemberRepository = treeMemberRepository;
        this.treeAccessService = treeAccessService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<MemberDtos.MemberResponse> listMembers(Long treeId, Long actorUserId) {
        treeAccessService.requireOwner(treeId, actorUserId);
        return treeMemberRepository.findAllByTreeIdWithUser(treeId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MemberDtos.MemberResponse updateMemberRole(Long treeId, Long memberId, TreeRole newRole,
                                                      User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        TreeMember target = treeMemberRepository.findById(memberId)
                .filter(m -> m.getTree().getId().equals(treeId))
                .orElseThrow(() -> new NotFoundException("Member not found in this family tree."));

        if (target.getRole() == TreeRole.OWNER && newRole != TreeRole.OWNER) {
            long ownerCount = treeMemberRepository.countByTreeIdAndRole(treeId, TreeRole.OWNER);
            if (ownerCount <= 1) {
                throw new BadRequestException("A family tree must have at least one owner.");
            }
        }

        TreeRole oldRole = target.getRole();
        target.setRole(newRole);
        target = treeMemberRepository.save(target);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "MEMBER_ROLE_CHANGED", "TREE_MEMBER",
                String.valueOf(target.getUser().getId()),
                "Changed " + target.getUser().getEmail() + " role from " + oldRole + " to " + newRole, httpReq);

        return toResponse(target);
    }

    @Transactional
    public void removeMember(Long treeId, Long memberId, User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        TreeMember target = treeMemberRepository.findById(memberId)
                .filter(m -> m.getTree().getId().equals(treeId))
                .orElseThrow(() -> new NotFoundException("Member not found in this family tree."));

        if (target.getUser().getId().equals(actor.getId())) {
            throw new BadRequestException("You cannot remove yourself from the tree while you are managing it.");
        }
        if (target.getRole() == TreeRole.OWNER) {
            long ownerCount = treeMemberRepository.countByTreeIdAndRole(treeId, TreeRole.OWNER);
            if (ownerCount <= 1) {
                throw new BadRequestException("Cannot remove the last owner of the family tree.");
            }
        }

        String removedEmail = target.getUser().getEmail();
        Long removedUserId = target.getUser().getId();
        treeMemberRepository.delete(target);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "MEMBER_REMOVED", "TREE_MEMBER",
                String.valueOf(removedUserId), "Removed member " + removedEmail, httpReq);
    }

    @Transactional
    public void linkSelfPerson(Long treeId, Long personId, User actor) {
        TreeMember member = treeAccessService.requireMember(treeId, actor.getId());
        if (personId != null) {
            treeAccessService.requirePersonInTree(treeId, personId);
        }
        member.setLinkedPersonId(personId);
        treeMemberRepository.save(member);
    }

    private MemberDtos.MemberResponse toResponse(TreeMember m) {
        return new MemberDtos.MemberResponse(
                m.getId(),
                m.getUser().getId(),
                m.getUser().getFullName(),
                m.getUser().getEmail(),
                m.getRole(),
                m.getLinkedPersonId(),
                m.getJoinedAt()
        );
    }
}
