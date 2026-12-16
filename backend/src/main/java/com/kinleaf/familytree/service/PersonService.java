package com.kinleaf.familytree.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinleaf.familytree.dto.EditProposalDtos;
import com.kinleaf.familytree.dto.PersonDtos;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.exception.ForbiddenException;
import com.kinleaf.familytree.model.EditProposal;
import com.kinleaf.familytree.model.Gender;
import com.kinleaf.familytree.model.Person;
import com.kinleaf.familytree.model.ProposalStatus;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.EditProposalRepository;
import com.kinleaf.familytree.repository.PersonRepository;
import com.kinleaf.familytree.repository.RelationshipRepository;
import com.kinleaf.familytree.security.InputSanitizer;
import com.kinleaf.familytree.security.TreeAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Service
public class PersonService {

    private final PersonRepository personRepository;
    private final RelationshipRepository relationshipRepository;
    private final EditProposalRepository editProposalRepository;
    private final TreeAccessService treeAccessService;
    private final RelationshipService relationshipService;
    private final PhotoStorageService photoStorageService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public PersonService(PersonRepository personRepository,
                         RelationshipRepository relationshipRepository,
                         EditProposalRepository editProposalRepository,
                         TreeAccessService treeAccessService,
                         RelationshipService relationshipService,
                         PhotoStorageService photoStorageService,
                         AuditService auditService,
                         ObjectMapper objectMapper) {
        this.personRepository = personRepository;
        this.relationshipRepository = relationshipRepository;
        this.editProposalRepository = editProposalRepository;
        this.treeAccessService = treeAccessService;
        this.relationshipService = relationshipService;
        this.photoStorageService = photoStorageService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<PersonDtos.PersonResponse> listPeople(Long treeId, TreeMember member) {
        return personRepository.findAllByTreeIdOrderByCreatedAtAsc(treeId).stream()
                .map(p -> toResponse(p, member))
                .toList();
    }

    @Transactional
    public PersonDtos.PersonResponse createPerson(Long treeId, PersonDtos.PersonRequest req,
                                                  User actor, HttpServletRequest httpReq) {
        TreeMember member = treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        Person saved = saveNewPerson(treeId, req.originalName(), req.localizedNames(), req.gender(), req.dateOfBirth(), req.notes(), actor.getId());
        auditService.log(treeId, actor.getId(), actor.getEmail(), "PERSON_CREATED", "PERSON",
                String.valueOf(saved.getId()), "Added person " + saved.getOriginalName(), httpReq);
        return toResponse(saved, member);
    }

    @Transactional
    public PersonDtos.PersonResponse addRelative(Long treeId, PersonDtos.AddRelativeRequest req,
                                                 User actor, HttpServletRequest httpReq) {
        TreeMember member = treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        treeAccessService.requirePersonInTree(treeId, req.anchorPersonId());

        Person targetPerson;
        if (req.existingRelativeId() != null) {
            targetPerson = treeAccessService.requirePersonInTree(treeId, req.existingRelativeId());
        } else {
            String cleanName = InputSanitizer.cleanSingleLine(req.originalName(), 120);
            if (cleanName == null) {
                throw new BadRequestException("Please enter the relative's name or choose an existing person.");
            }
            Gender gender = req.gender() != null ? req.gender() : inferGenderFromRole(req.relationRole());
            targetPerson = saveNewPerson(treeId, cleanName, req.localizedNames(), gender, req.dateOfBirth(), req.notes(), actor.getId());
        }

        relationshipService.createByRole(treeId, req.anchorPersonId(), targetPerson.getId(),
                req.relationRole(), req.viaPersonId(), actor, httpReq);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "PERSON_CREATED", "PERSON",
                String.valueOf(targetPerson.getId()), "Added relative " + targetPerson.getOriginalName() + " (" + req.relationRole() + ")", httpReq);

        return toResponse(targetPerson, member);
    }

    @Transactional
    public PersonDtos.PersonSaveResult updatePerson(Long treeId, Long personId, PersonDtos.PersonRequest req,
                                                    User actor, HttpServletRequest httpReq) {
        TreeMember member = treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        Person person = treeAccessService.requirePersonInTree(treeId, personId);

        String cleanName = InputSanitizer.cleanSingleLine(req.originalName(), 120);
        if (cleanName == null) {
            throw new BadRequestException("Name is required.");
        }
        Map<String, String> cleanLoc = InputSanitizer.cleanLocalizedNames(req.localizedNames());
        String cleanNotes = InputSanitizer.cleanText(req.notes(), 2000);

        if (canDirectlyModify(member, person)) {
            person.setOriginalName(cleanName);
            person.setLocalizedNames(cleanLoc);
            person.setGender(req.gender());
            person.setDateOfBirth(req.dateOfBirth());
            person.setNotes(cleanNotes);
            person = personRepository.save(person);

            auditService.log(treeId, actor.getId(), actor.getEmail(), "PERSON_UPDATED", "PERSON",
                    String.valueOf(person.getId()), "Updated " + person.getOriginalName(), httpReq);

            return new PersonDtos.PersonSaveResult(false, "Saved changes.", toResponse(person, member), null);
        }

        // Editor editing an existing entry created by another member -> submit proposal for Owner review
        EditProposalDtos.ProposedChanges changes = new EditProposalDtos.ProposedChanges(
                cleanName, cleanLoc, req.gender(), req.dateOfBirth(), cleanNotes
        );
        EditProposal proposal = new EditProposal();
        proposal.setTreeId(treeId);
        proposal.setPersonId(person.getId());
        proposal.setProposedByUserId(actor.getId());
        proposal.setStatus(ProposalStatus.PENDING);
        try {
            proposal.setProposedChangesJson(objectMapper.writeValueAsString(changes));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize proposed changes", e);
        }
        proposal = editProposalRepository.save(proposal);

        auditService.log(treeId, actor.getId(), actor.getEmail(), "EDIT_PROPOSED", "PERSON",
                String.valueOf(person.getId()), "Proposed edit to " + person.getOriginalName(), httpReq);

        EditProposalDtos.EditProposalResponse proposalResp = new EditProposalDtos.EditProposalResponse(
                proposal.getId(), treeId, person.getId(), person.getOriginalName(),
                actor.getId(), actor.getFullName(), proposal.getStatus(), changes,
                null, proposal.getCreatedAt(), null
        );
        return new PersonDtos.PersonSaveResult(
                true,
                "Your edit has been submitted to the tree owner for approval.",
                toResponse(person, member),
                proposalResp
        );
    }

    @Transactional
    public PersonDtos.PersonResponse uploadPhoto(Long treeId, Long personId, MultipartFile file,
                                                 User actor, HttpServletRequest httpReq) {
        TreeMember member = treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        Person person = treeAccessService.requirePersonInTree(treeId, personId);
        if (!canDirectlyModify(member, person)) {
            throw new ForbiddenException("Only the owner or branch creator can directly update this person's photo.");
        }

        PhotoStorageService.StoredPhoto stored = photoStorageService.storeSafePhoto(file);
        String oldFilename = person.getPhotoFilename();
        person.setPhotoFilename(stored.filename());
        person.setPhotoContentType(stored.contentType());
        person = personRepository.save(person);

        if (oldFilename != null) {
            photoStorageService.deleteQuietly(oldFilename);
        }

        auditService.log(treeId, actor.getId(), actor.getEmail(), "PERSON_PHOTO_UPDATED", "PERSON",
                String.valueOf(person.getId()), "Updated photo for " + person.getOriginalName(), httpReq);
        return toResponse(person, member);
    }

    @Transactional(readOnly = true)
    public PhotoPayload loadPhoto(Long treeId, Long personId, Long userId) {
        treeAccessService.requireMember(treeId, userId);
        Person person = treeAccessService.requirePersonInTree(treeId, personId);
        byte[] bytes = photoStorageService.loadPhotoBytes(person.getPhotoFilename());
        return new PhotoPayload(bytes, person.getPhotoContentType() != null ? person.getPhotoContentType() : "image/png");
    }

    @Transactional
    public void deletePerson(Long treeId, Long personId, User actor, HttpServletRequest httpReq) {
        TreeMember member = treeAccessService.requireEditorOrOwner(treeId, actor.getId());
        Person person = treeAccessService.requirePersonInTree(treeId, personId);

        if (!canDirectlyModify(member, person)) {
            throw new ForbiddenException("Editors can only delete entries they created in their own branch.");
        }

        String oldPhoto = person.getPhotoFilename();
        String name = person.getOriginalName();
        relationshipRepository.deleteAllInvolvingPerson(treeId, personId);
        personRepository.delete(person);
        if (oldPhoto != null) {
            photoStorageService.deleteQuietly(oldPhoto);
        }

        auditService.log(treeId, actor.getId(), actor.getEmail(), "PERSON_DELETED", "PERSON",
                String.valueOf(personId), "Deleted person " + name, httpReq);
    }

    public boolean canDirectlyModify(TreeMember member, Person person) {
        if (member.getRole() == TreeRole.OWNER) {
            return true;
        }
        if (member.getRole() == TreeRole.EDITOR) {
            if (person.getCreatedByUserId().equals(member.getUser().getId())) {
                return true;
            }
            return member.getLinkedPersonId() != null && member.getLinkedPersonId().equals(person.getId());
        }
        return false;
    }

    public PersonDtos.PersonResponse toResponse(Person p, TreeMember viewerMember) {
        boolean hasPhoto = p.getPhotoFilename() != null && !p.getPhotoFilename().isBlank();
        String photoUrl = hasPhoto ? "/api/trees/" + p.getTreeId() + "/people/" + p.getId() + "/photo" : null;
        return new PersonDtos.PersonResponse(
                p.getId(),
                p.getTreeId(),
                p.getOriginalName(),
                p.getLocalizedNames(),
                p.getGender(),
                p.getDateOfBirth(),
                hasPhoto,
                photoUrl,
                p.getNotes(),
                p.getCreatedByUserId(),
                canDirectlyModify(viewerMember, p),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    private Person saveNewPerson(Long treeId, String rawName, Map<String, String> localizedNames,
                                 Gender gender, java.time.LocalDate dob, String rawNotes, Long actorUserId) {
        String cleanName = InputSanitizer.cleanSingleLine(rawName, 120);
        if (cleanName == null) {
            throw new BadRequestException("Name is required.");
        }
        Person p = new Person();
        p.setTreeId(treeId);
        p.setOriginalName(cleanName);
        p.setLocalizedNames(InputSanitizer.cleanLocalizedNames(localizedNames));
        p.setGender(gender != null ? gender : Gender.PREFER_NOT_TO_SAY);
        p.setDateOfBirth(dob);
        p.setNotes(InputSanitizer.cleanText(rawNotes, 2000));
        p.setCreatedByUserId(actorUserId);
        return personRepository.save(p);
    }

    private Gender inferGenderFromRole(String role) {
        if (role == null) return Gender.PREFER_NOT_TO_SAY;
        return switch (role.trim().toUpperCase()) {
            case "FATHER", "SON", "BROTHER", "GRANDFATHER", "UNCLE", "GRANDSON", "NEPHEW" -> Gender.MALE;
            case "MOTHER", "DAUGHTER", "SISTER", "GRANDMOTHER", "AUNT", "GRANDDAUGHTER", "NIECE" -> Gender.FEMALE;
            default -> Gender.PREFER_NOT_TO_SAY;
        };
    }

    public record PhotoPayload(byte[] bytes, String contentType) {}
}
