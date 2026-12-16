package com.kinleaf.familytree.service;

import com.kinleaf.familytree.config.AppProperties;
import com.kinleaf.familytree.dto.InviteDtos;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.exception.NotFoundException;
import com.kinleaf.familytree.model.FamilyTree;
import com.kinleaf.familytree.model.InviteToken;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.InviteTokenRepository;
import com.kinleaf.familytree.repository.TreeMemberRepository;
import com.kinleaf.familytree.security.InputSanitizer;
import com.kinleaf.familytree.security.JwtService;
import com.kinleaf.familytree.security.TreeAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class InviteService {

    private final InviteTokenRepository inviteTokenRepository;
    private final TreeMemberRepository treeMemberRepository;
    private final TreeAccessService treeAccessService;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    public InviteService(InviteTokenRepository inviteTokenRepository,
                         TreeMemberRepository treeMemberRepository,
                         TreeAccessService treeAccessService,
                         JwtService jwtService,
                         AuditService auditService,
                         AppProperties appProperties) {
        this.inviteTokenRepository = inviteTokenRepository;
        this.treeMemberRepository = treeMemberRepository;
        this.treeAccessService = treeAccessService;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.appProperties = appProperties;
    }

    @Transactional(readOnly = true)
    public List<InviteDtos.InviteSummaryResponse> listInvites(Long treeId, Long actorUserId) {
        treeAccessService.requireOwner(treeId, actorUserId);
        return inviteTokenRepository.findAllByTreeIdOrderByCreatedAtDesc(treeId).stream()
                .map(i -> new InviteDtos.InviteSummaryResponse(
                        i.getId(), i.getTreeId(), i.getRole(), i.getLabel(),
                        i.getExpiresAt(), i.isRevoked(), i.getUseCount(), i.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public InviteDtos.CreatedInviteResponse createInvite(Long treeId, InviteDtos.CreateInviteRequest req,
                                                         User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        treeAccessService.requireTreeExists(treeId);
        if (req.role() == TreeRole.OWNER) {
            throw new BadRequestException("Invite links can grant Editor or Viewer access. You can promote a joined member to Owner in Members settings.");
        }

        String rawToken = jwtService.generateRandomOpaqueToken();
        InviteToken invite = new InviteToken();
        invite.setTreeId(treeId);
        invite.setTokenHash(jwtService.sha256Hex(rawToken));
        invite.setRole(req.role());
        invite.setLabel(InputSanitizer.cleanSingleLine(req.label(), 100));
        invite.setExpiresAt(Instant.now().plus(Duration.ofHours(req.expiresInHours())));
        invite.setCreatedByUserId(actor.getId());
        invite = inviteTokenRepository.save(invite);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "INVITE_CREATED", "INVITE",
                String.valueOf(invite.getId()), "Created " + invite.getRole() + " invite", httpReq);

        return toCreatedResponse(invite, rawToken);
    }

    @Transactional
    public InviteDtos.CreatedInviteResponse regenerateInvite(Long treeId, Long inviteId,
                                                             User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        InviteToken existing = inviteTokenRepository.findByIdAndTreeId(inviteId, treeId)
                .orElseThrow(() -> new NotFoundException("Invite link not found."));

        existing.setRevoked(true);
        inviteTokenRepository.save(existing);

        long originalHours = Math.max(24L, Duration.between(existing.getCreatedAt(), existing.getExpiresAt()).toHours());
        long cappedHours = Math.min(720L, originalHours);

        String rawToken = jwtService.generateRandomOpaqueToken();
        InviteToken replacement = new InviteToken();
        replacement.setTreeId(treeId);
        replacement.setTokenHash(jwtService.sha256Hex(rawToken));
        replacement.setRole(existing.getRole());
        replacement.setLabel(existing.getLabel());
        replacement.setExpiresAt(Instant.now().plus(Duration.ofHours(cappedHours)));
        replacement.setCreatedByUserId(actor.getId());
        replacement = inviteTokenRepository.save(replacement);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "INVITE_REGENERATED", "INVITE",
                String.valueOf(replacement.getId()), "Regenerated invite replacing #" + existing.getId(), httpReq);

        return toCreatedResponse(replacement, rawToken);
    }

    @Transactional
    public void revokeInvite(Long treeId, Long inviteId, User actor, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, actor.getId());
        InviteToken existing = inviteTokenRepository.findByIdAndTreeId(inviteId, treeId)
                .orElseThrow(() -> new NotFoundException("Invite link not found."));
        existing.setRevoked(true);
        inviteTokenRepository.save(existing);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "INVITE_REVOKED", "INVITE",
                String.valueOf(inviteId), "Revoked invite link", httpReq);
    }

    @Transactional
    public InviteDtos.AcceptInviteResponse acceptInvite(InviteDtos.AcceptInviteRequest req,
                                                        User actor, HttpServletRequest httpReq) {
        String tokenHash = jwtService.sha256Hex(req.token().trim());
        InviteToken invite = inviteTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("This invite link is invalid, expired, or has been revoked."));

        if (invite.isRevoked() || invite.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This invite link is invalid, expired, or has been revoked.");
        }

        FamilyTree tree = treeAccessService.requireTreeExists(invite.getTreeId());
        Optional<TreeMember> existingMember = treeMemberRepository.findByTreeIdAndUserId(tree.getId(), actor.getId());

        TreeRole effectiveRole;
        String message;
        if (existingMember.isPresent()) {
            TreeMember member = existingMember.get();
            effectiveRole = highestRole(member.getRole(), invite.getRole());
            if (effectiveRole != member.getRole()) {
                member.setRole(effectiveRole);
                treeMemberRepository.save(member);
                message = "Your role in \"" + tree.getName() + "\" was updated to " + effectiveRole + ".";
            } else {
                message = "You are already a member of \"" + tree.getName() + "\".";
            }
        } else {
            TreeMember member = new TreeMember();
            member.setTree(tree);
            member.setUser(actor);
            member.setRole(invite.getRole());
            treeMemberRepository.save(member);
            effectiveRole = invite.getRole();
            message = "You joined \"" + tree.getName() + "\" as " + effectiveRole + ".";
        }

        invite.setUseCount(invite.getUseCount() + 1);
        inviteTokenRepository.save(invite);

        auditService.log(tree.getId(), actor.getId(), actor.getEmail(), "INVITE_ACCEPTED", "TREE_MEMBER",
                String.valueOf(actor.getId()), "Joined via invite with role " + effectiveRole, httpReq);

        return new InviteDtos.AcceptInviteResponse(tree.getId(), tree.getName(), effectiveRole, message);
    }

    private TreeRole highestRole(TreeRole current, TreeRole incoming) {
        if (current == TreeRole.OWNER || incoming == TreeRole.OWNER) return TreeRole.OWNER;
        if (current == TreeRole.EDITOR || incoming == TreeRole.EDITOR) return TreeRole.EDITOR;
        return TreeRole.VIEWER;
    }

    private InviteDtos.CreatedInviteResponse toCreatedResponse(InviteToken invite, String rawToken) {
        String base = appProperties.getBaseUrl().replaceAll("/+$", "");
        String url = base + "/invite/" + rawToken;
        return new InviteDtos.CreatedInviteResponse(
                invite.getId(),
                invite.getTreeId(),
                invite.getRole(),
                invite.getLabel(),
                invite.getExpiresAt(),
                url,
                invite.getCreatedAt()
        );
    }
}
