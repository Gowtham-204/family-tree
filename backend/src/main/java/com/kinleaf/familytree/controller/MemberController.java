package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.MemberDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trees/{treeId}/members")
public class MemberController {

    private final MemberService memberService;
    private final UserRepository userRepository;

    public MemberController(MemberService memberService, UserRepository userRepository) {
        this.memberService = memberService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<MemberDtos.MemberResponse> listMembers(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        return memberService.listMembers(treeId, principal.getId());
    }

    @PatchMapping("/{memberId}/role")
    public MemberDtos.MemberResponse updateRole(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long memberId,
            @Valid @RequestBody MemberDtos.UpdateMemberRoleRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return memberService.updateMemberRole(treeId, memberId, request.role(), actor, httpReq);
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<Void> removeMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long memberId,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        memberService.removeMember(treeId, memberId, actor, httpReq);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/me/link-person")
    public ResponseEntity<Void> linkSelfPerson(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @RequestBody MemberDtos.LinkSelfPersonRequest request) {
        User actor = requireUser(principal.getId());
        memberService.linkSelfPerson(treeId, request.personId(), actor);
        return ResponseEntity.noContent().build();
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
}
