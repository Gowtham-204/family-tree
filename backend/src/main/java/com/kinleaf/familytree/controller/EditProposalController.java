package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.EditProposalDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.EditProposalService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trees/{treeId}/proposals")
public class EditProposalController {

    private final EditProposalService editProposalService;
    private final UserRepository userRepository;

    public EditProposalController(EditProposalService editProposalService, UserRepository userRepository) {
        this.editProposalService = editProposalService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<EditProposalDtos.EditProposalResponse> listProposals(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        return editProposalService.listProposals(treeId, principal.getId());
    }

    @PostMapping("/{proposalId}/approve")
    public EditProposalDtos.EditProposalResponse approve(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long proposalId,
            @Valid @RequestBody(required = false) EditProposalDtos.ReviewProposalRequest request,
            HttpServletRequest httpReq) {
        User reviewer = requireUser(principal.getId());
        return editProposalService.approve(treeId, proposalId, request, reviewer, httpReq);
    }

    @PostMapping("/{proposalId}/reject")
    public EditProposalDtos.EditProposalResponse reject(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long proposalId,
            @Valid @RequestBody(required = false) EditProposalDtos.ReviewProposalRequest request,
            HttpServletRequest httpReq) {
        User reviewer = requireUser(principal.getId());
        return editProposalService.reject(treeId, proposalId, request, reviewer, httpReq);
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
}
