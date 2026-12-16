package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.RelationshipDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.TreeAccessService;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.RelationshipService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trees/{treeId}/relationships")
public class RelationshipController {

    private final RelationshipService relationshipService;
    private final TreeAccessService treeAccessService;
    private final UserRepository userRepository;

    public RelationshipController(RelationshipService relationshipService,
                                  TreeAccessService treeAccessService,
                                  UserRepository userRepository) {
        this.relationshipService = relationshipService;
        this.treeAccessService = treeAccessService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<RelationshipDtos.RelationshipResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        treeAccessService.requireMember(treeId, principal.getId());
        return relationshipService.listForTree(treeId);
    }

    @PostMapping
    public ResponseEntity<List<RelationshipDtos.RelationshipResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @Valid @RequestBody RelationshipDtos.CreateRelationshipRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        List<RelationshipDtos.RelationshipResponse> created = relationshipService.createByRole(
                treeId, request.anchorPersonId(), request.targetPersonId(),
                request.relationRole(), request.viaPersonId(), actor, httpReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{relationshipId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long relationshipId,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        relationshipService.deleteRelationship(treeId, relationshipId, actor, httpReq);
        return ResponseEntity.noContent().build();
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
}
