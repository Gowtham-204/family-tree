package com.kinleaf.familytree.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinleaf.familytree.dto.EditProposalDtos;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.exception.NotFoundException;
import com.kinleaf.familytree.model.EditProposal;
import com.kinleaf.familytree.model.Person;
import com.kinleaf.familytree.model.ProposalStatus;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.EditProposalRepository;
import com.kinleaf.familytree.repository.PersonRepository;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.InputSanitizer;
import com.kinleaf.familytree.security.TreeAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EditProposalService {

    private final EditProposalRepository editProposalRepository;
    private final PersonRepository personRepository;
    private final UserRepository userRepository;
    private final TreeAccessService treeAccessService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public EditProposalService(EditProposalRepository editProposalRepository,
                               PersonRepository personRepository,
                               UserRepository userRepository,
                               TreeAccessService treeAccessService,
                               AuditService auditService,
                               ObjectMapper objectMapper) {
        this.editProposalRepository = editProposalRepository;
        this.personRepository = personRepository;
        this.userRepository = userRepository;
        this.treeAccessService = treeAccessService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<EditProposalDtos.EditProposalResponse> listProposals(Long treeId, Long actorUserId) {
        treeAccessService.requireOwner(treeId, actorUserId);
        List<EditProposal> proposals = editProposalRepository.findAllByTreeIdOrderByCreatedAtDesc(treeId);
        Map<Long, String> personNames = personRepository.findAllByTreeIdOrderByCreatedAtAsc(treeId).stream()
                .collect(Collectors.toMap(Person::getId, Person::getOriginalName));
        Map<Long, String> userNames = userRepository.findAllById(
                proposals.stream().map(EditProposal::getProposedByUserId).collect(Collectors.toSet())
        ).stream().collect(Collectors.toMap(User::getId, User::getFullName));

        return proposals.stream()
                .map(p -> toResponse(p, personNames.getOrDefault(p.getPersonId(), "Person"),
                        userNames.getOrDefault(p.getProposedByUserId(), "Family Member")))
                .toList();
    }

    @Transactional
    public EditProposalDtos.EditProposalResponse approve(Long treeId, Long proposalId,
                                                         EditProposalDtos.ReviewProposalRequest req,
                                                         User reviewer, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, reviewer.getId());
        EditProposal proposal = editProposalRepository.findByIdAndTreeId(proposalId, treeId)
                .orElseThrow(() -> new NotFoundException("Edit request not found."));
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BadRequestException("This edit request has already been reviewed.");
        }

        Person person = treeAccessService.requirePersonInTree(treeId, proposal.getPersonId());
        EditProposalDtos.ProposedChanges changes = parseChanges(proposal.getProposedChangesJson());

        if (changes.originalName() != null) {
            person.setOriginalName(InputSanitizer.cleanSingleLine(changes.originalName(), 120));
        }
        if (changes.localizedNames() != null) {
            person.setLocalizedNames(InputSanitizer.cleanLocalizedNames(changes.localizedNames()));
        }
        if (changes.gender() != null) {
            person.setGender(changes.gender());
        }
        person.setDateOfBirth(changes.dateOfBirth());
        person.setNotes(InputSanitizer.cleanText(changes.notes(), 2000));
        personRepository.save(person);

        proposal.setStatus(ProposalStatus.APPROVED);
        proposal.setReviewerUserId(reviewer.getId());
        proposal.setReviewNote(req != null ? InputSanitizer.cleanSingleLine(req.reviewNote(), 300) : null);
        proposal.setReviewedAt(Instant.now());
        proposal = editProposalRepository.save(proposal);

        auditService.log(treeId, reviewer.getId(), reviewer.getEmail(), "EDIT_APPROVED", "EDIT_PROPOSAL",
                String.valueOf(proposal.getId()), "Approved edit for " + person.getOriginalName(), httpReq);

        String proposerName = userRepository.findById(proposal.getProposedByUserId())
                .map(User::getFullName).orElse("Family Member");
        return toResponse(proposal, person.getOriginalName(), proposerName);
    }

    @Transactional
    public EditProposalDtos.EditProposalResponse reject(Long treeId, Long proposalId,
                                                        EditProposalDtos.ReviewProposalRequest req,
                                                        User reviewer, HttpServletRequest httpReq) {
        treeAccessService.requireOwner(treeId, reviewer.getId());
        EditProposal proposal = editProposalRepository.findByIdAndTreeId(proposalId, treeId)
                .orElseThrow(() -> new NotFoundException("Edit request not found."));
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BadRequestException("This edit request has already been reviewed.");
        }

        Person person = treeAccessService.requirePersonInTree(treeId, proposal.getPersonId());

        proposal.setStatus(ProposalStatus.REJECTED);
        proposal.setReviewerUserId(reviewer.getId());
        proposal.setReviewNote(req != null ? InputSanitizer.cleanSingleLine(req.reviewNote(), 300) : null);
        proposal.setReviewedAt(Instant.now());
        proposal = editProposalRepository.save(proposal);

        auditService.log(treeId, reviewer.getId(), reviewer.getEmail(), "EDIT_REJECTED", "EDIT_PROPOSAL",
                String.valueOf(proposal.getId()), "Rejected edit for " + person.getOriginalName(), httpReq);

        String proposerName = userRepository.findById(proposal.getProposedByUserId())
                .map(User::getFullName).orElse("Family Member");
        return toResponse(proposal, person.getOriginalName(), proposerName);
    }

    private EditProposalDtos.ProposedChanges parseChanges(String json) {
        try {
            return objectMapper.readValue(json, EditProposalDtos.ProposedChanges.class);
        } catch (Exception e) {
            throw new IllegalStateException("Corrupt edit proposal payload", e);
        }
    }

    private EditProposalDtos.EditProposalResponse toResponse(EditProposal p, String personName, String proposerName) {
        return new EditProposalDtos.EditProposalResponse(
                p.getId(),
                p.getTreeId(),
                p.getPersonId(),
                personName,
                p.getProposedByUserId(),
                proposerName,
                p.getStatus(),
                parseChanges(p.getProposedChangesJson()),
                p.getReviewNote(),
                p.getCreatedAt(),
                p.getReviewedAt()
        );
    }
}
