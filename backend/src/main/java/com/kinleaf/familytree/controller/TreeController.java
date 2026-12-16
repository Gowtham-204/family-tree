package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.TreeDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.TreeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trees")
public class TreeController {

    private final TreeService treeService;
    private final UserRepository userRepository;

    public TreeController(TreeService treeService, UserRepository userRepository) {
        this.treeService = treeService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<TreeDtos.TreeSummaryResponse> listMyTrees(@AuthenticationPrincipal UserPrincipal principal) {
        return treeService.listMyTrees(principal.getId());
    }

    @PostMapping
    public ResponseEntity<TreeDtos.TreeSummaryResponse> createTree(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TreeDtos.CreateTreeRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(treeService.createTree(request, actor, httpReq));
    }

    @GetMapping("/{treeId}")
    public TreeDtos.TreeDetailResponse getTree(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        return treeService.getTreeDetail(treeId, principal.getId());
    }

    @PutMapping("/{treeId}")
    public TreeDtos.TreeSummaryResponse updateTree(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @Valid @RequestBody TreeDtos.UpdateTreeRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return treeService.updateTree(treeId, request, actor, httpReq);
    }

    @DeleteMapping("/{treeId}")
    public ResponseEntity<Void> deleteTree(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        treeService.deleteTree(treeId, actor, httpReq);
        return ResponseEntity.noContent().build();
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
}
