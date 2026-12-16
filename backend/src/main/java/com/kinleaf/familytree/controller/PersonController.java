package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.PersonDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.TreeAccessService;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.PersonService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/trees/{treeId}/people")
public class PersonController {

    private final PersonService personService;
    private final TreeAccessService treeAccessService;
    private final UserRepository userRepository;

    public PersonController(PersonService personService,
                            TreeAccessService treeAccessService,
                            UserRepository userRepository) {
        this.personService = personService;
        this.treeAccessService = treeAccessService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<PersonDtos.PersonResponse> listPeople(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId) {
        TreeMember member = treeAccessService.requireMember(treeId, principal.getId());
        return personService.listPeople(treeId, member);
    }

    @PostMapping
    public ResponseEntity<PersonDtos.PersonResponse> createPerson(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @Valid @RequestBody PersonDtos.PersonRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(personService.createPerson(treeId, request, actor, httpReq));
    }

    @PostMapping("/relative")
    public ResponseEntity<PersonDtos.PersonResponse> addRelative(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @Valid @RequestBody PersonDtos.AddRelativeRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(personService.addRelative(treeId, request, actor, httpReq));
    }

    @PutMapping("/{personId}")
    public PersonDtos.PersonSaveResult updatePerson(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long personId,
            @Valid @RequestBody PersonDtos.PersonRequest request,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return personService.updatePerson(treeId, personId, request, actor, httpReq);
    }

    @PostMapping(value = "/{personId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PersonDtos.PersonResponse uploadPhoto(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long personId,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        return personService.uploadPhoto(treeId, personId, file, actor, httpReq);
    }

    @GetMapping("/{personId}/photo")
    public ResponseEntity<byte[]> getPhoto(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long personId) {
        PersonService.PhotoPayload payload = personService.loadPhoto(treeId, personId, principal.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .header(HttpHeaders.X_CONTENT_TYPE_OPTIONS, "nosniff")
                .body(payload.bytes());
    }

    @DeleteMapping("/{personId}")
    public ResponseEntity<Void> deletePerson(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long treeId,
            @PathVariable Long personId,
            HttpServletRequest httpReq) {
        User actor = requireUser(principal.getId());
        personService.deletePerson(treeId, personId, actor, httpReq);
        return ResponseEntity.noContent().build();
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
}
