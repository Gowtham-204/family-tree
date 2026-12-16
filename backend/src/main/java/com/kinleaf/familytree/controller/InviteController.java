package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.InviteDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.InviteService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class InviteController {

    private final InviteService inviteService;
    private final UserRepository userRepository;

    public InviteController(InviteService inviteService, UserRepository userRepository) {
        this.inviteService = inviteService;
        this.userRepository = userRepository;
    }

    @GetMapping("/api/trees/{treeId}/invites")
    public List<InviteDtos.InviteSummaryResponse> listInvites(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        return inviteService.listInvites(treeId, principal.getId());
    }

    @PostMapping("/api/trees/{treeId}/invites")
    public ResponseEntity<InviteDtos.CreatedInviteResponse> createInvite(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @Valid @RequestBody InviteDtos.CreateInviteRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inviteService.createInvite(treeId, request, actor, httpReq));
    }

    @PostMapping("/api/trees/{treeId}/invites/{inviteId}/regenerate")
    public InviteDtos.CreatedInviteResponse regenerateInvite(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long inviteId,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return inviteService.regenerateInvite(treeId, inviteId, actor, httpReq);
    }

    @PostMapping("/api/trees/{treeId}/invites/{inviteId}/revoke")
    public ResponseEntity<Void> revokeInvite(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long inviteId,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        inviteService.revokeInvite(treeId, inviteId, actor, httpReq);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/invites/accept")
    public InviteDtos.AcceptInviteResponse acceptInvite(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InviteDtos.AcceptInviteRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return inviteService.acceptInvite(request, actor, httpReq);
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
}
