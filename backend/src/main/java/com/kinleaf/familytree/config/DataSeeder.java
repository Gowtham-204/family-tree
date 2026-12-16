package com.kinleaf.familytree.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinleaf.familytree.dto.EditProposalDtos;
import com.kinleaf.familytree.model.*;
import com.kinleaf.familytree.repository.*;
import com.kinleaf.familytree.service.AuditService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final FamilyTreeRepository familyTreeRepository;
    private final TreeMemberRepository treeMemberRepository;
    private final PersonRepository personRepository;
    private final RelationshipRepository relationshipRepository;
    private final EditProposalRepository editProposalRepository;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public DataSeeder(AppProperties appProperties,
                      UserRepository userRepository,
                      FamilyTreeRepository familyTreeRepository,
                      TreeMemberRepository treeMemberRepository,
                      PersonRepository personRepository,
                      RelationshipRepository relationshipRepository,
                      EditProposalRepository editProposalRepository,
                      AuditService auditService,
                      PasswordEncoder passwordEncoder,
                      ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.familyTreeRepository = familyTreeRepository;
        this.treeMemberRepository = treeMemberRepository;
        this.personRepository = personRepository;
        this.relationshipRepository = relationshipRepository;
        this.editProposalRepository = editProposalRepository;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) {
            return;
        }
        String demoEmail = "demo@kinleaf.app";
        if (userRepository.existsByEmailIgnoreCase(demoEmail)) {
            return;
        }

        String demoPassword = appProperties.getSeed().getDemoPassword();
        User owner = new User();
        owner.setFullName("Aarav Rao");
        owner.setEmail(demoEmail);
        owner.setPasswordHash(passwordEncoder.encode(demoPassword));
        owner.setPreferredLanguage("en");
        owner = userRepository.save(owner);

        User editor = new User();
        editor.setFullName("Ananya Rao");
        editor.setEmail("relative@kinleaf.app");
        editor.setPasswordHash(passwordEncoder.encode(demoPassword));
        editor.setPreferredLanguage("hi");
        editor = userRepository.save(editor);

        FamilyTree tree = new FamilyTree();
        tree.setName("Rao & Sharma Heritage Tree");
        tree.setDescription("Three generations of our family across Hyderabad, Pune, and Bengaluru.");
        tree.setCreatedByUserId(owner.getId());
        tree = familyTreeRepository.save(tree);

        TreeMember ownerMember = new TreeMember();
        ownerMember.setTree(tree);
        ownerMember.setUser(owner);
        ownerMember.setRole(TreeRole.OWNER);
        treeMemberRepository.save(ownerMember);

        TreeMember editorMember = new TreeMember();
        editorMember.setTree(tree);
        editorMember.setUser(editor);
        editorMember.setRole(TreeRole.EDITOR);
        treeMemberRepository.save(editorMember);

        Person grandfather = createPerson(tree.getId(), "Raghavendra Rao",
                Map.of("hi", "राघवेंद्र राव", "te", "రాఘవేంద్ర రావు", "ta", "ராகவேந்திர ராவ்", "kn", "ರಾಘವೇಂದ್ರ ರಾವ್", "ur", "راگھویندر راؤ"),
                Gender.MALE, LocalDate.of(1945, 4, 12), "Retired railway engineer and avid storyteller.", owner.getId());

        Person grandmother = createPerson(tree.getId(), "Lakshmi Devi",
                Map.of("hi", "लक्ष्मी देवी", "te", "లక్ష్మీ దేవి", "ta", "லக்ஷ்மி தேவி", "kn", "ಲಕ್ಷ್ಮೀ ದೇವಿ", "ml", "ലക്ഷ്മി ദേവി"),
                Gender.FEMALE, LocalDate.of(1950, 8, 21), "Known across the family for her mango pickle and Carnatic music.", owner.getId());

        Person father = createPerson(tree.getId(), "Suresh Rao",
                Map.of("hi", "सुरेश राव", "te", "సురేష్ రావు", "mr", "सुरेश राव", "bn", "সুরেশ রাও"),
                Gender.MALE, LocalDate.of(1972, 2, 14), "Architect based in Hyderabad.", owner.getId());

        Person mother = createPerson(tree.getId(), "Meena Sharma",
                Map.of("hi", "मीना शर्मा", "te", "మీనా శర్మ", "gu", "મીના શર્મા", "pa", "ਮੀਨਾ ਸ਼ਰਮਾ"),
                Gender.FEMALE, LocalDate.of(1975, 11, 5), "Botany professor who started our first paper family album.", owner.getId());

        Person uncle = createPerson(tree.getId(), "Rajesh Rao",
                Map.of("hi", "राजेश राव", "te", "రాజేష్ రావు", "or", "ରାଜେଶ ରାଓ"),
                Gender.MALE, LocalDate.of(1976, 6, 18), "Lives in Pune and organizes annual family reunions.", owner.getId());

        Person aunt = createPerson(tree.getId(), "Priya Nair",
                Map.of("hi", "प्रिया नायर", "ml", "പ്രിയ നായർ", "te", "ప్రియ నాయర్"),
                Gender.FEMALE, LocalDate.of(1978, 9, 30), "Pediatrician in Pune.", owner.getId());

        Person aarav = createPerson(tree.getId(), "Aarav Rao",
                Map.of("hi", "आरव राव", "te", "ఆరవ్ రావు", "kn", "ಆರವ್ ರಾವ್"),
                Gender.MALE, LocalDate.of(2000, 1, 19), "Maintaining this family tree for everyone.", owner.getId());

        Person ananya = createPerson(tree.getId(), "Ananya Rao",
                Map.of("hi", "अनन्या राव", "te", "అనన్య రావు", "ta", "அனன்யா ராவ்"),
                Gender.FEMALE, LocalDate.of(2003, 5, 27), "Joined as Editor to update cousins and photos.", editor.getId());

        Person kabir = createPerson(tree.getId(), "Kabir Rao",
                Map.of("hi", "कबीर राव", "te", "కబీర్ రావు", "ur", "کبیر راؤ"),
                Gender.MALE, LocalDate.of(2006, 12, 3), "Loves cricket and photography.", editor.getId());

        ownerMember.setLinkedPersonId(aarav.getId());
        treeMemberRepository.save(ownerMember);
        editorMember.setLinkedPersonId(ananya.getId());
        treeMemberRepository.save(editorMember);

        // Relationships
        link(tree.getId(), grandfather.getId(), grandmother.getId(), RelationType.SPOUSE, owner.getId());
        link(tree.getId(), grandfather.getId(), father.getId(), RelationType.PARENT_CHILD, owner.getId());
        link(tree.getId(), grandmother.getId(), father.getId(), RelationType.PARENT_CHILD, owner.getId());
        link(tree.getId(), grandfather.getId(), uncle.getId(), RelationType.PARENT_CHILD, owner.getId());
        link(tree.getId(), grandmother.getId(), uncle.getId(), RelationType.PARENT_CHILD, owner.getId());

        link(tree.getId(), father.getId(), mother.getId(), RelationType.SPOUSE, owner.getId());
        link(tree.getId(), father.getId(), aarav.getId(), RelationType.PARENT_CHILD, owner.getId());
        link(tree.getId(), mother.getId(), aarav.getId(), RelationType.PARENT_CHILD, owner.getId());
        link(tree.getId(), father.getId(), ananya.getId(), RelationType.PARENT_CHILD, owner.getId());
        link(tree.getId(), mother.getId(), ananya.getId(), RelationType.PARENT_CHILD, owner.getId());

        link(tree.getId(), uncle.getId(), aunt.getId(), RelationType.SPOUSE, owner.getId());
        link(tree.getId(), uncle.getId(), kabir.getId(), RelationType.PARENT_CHILD, editor.getId());
        link(tree.getId(), aunt.getId(), kabir.getId(), RelationType.PARENT_CHILD, editor.getId());

        // Seed one sample pending edit proposal from Ananya for Owner to review
        try {
            EditProposal proposal = new EditProposal();
            proposal.setTreeId(tree.getId());
            proposal.setPersonId(grandmother.getId());
            proposal.setProposedByUserId(editor.getId());
            proposal.setStatus(ProposalStatus.PENDING);
            Map<String, String> updatedNames = new LinkedHashMap<>(grandmother.getLocalizedNames());
            updatedNames.put("bn", "লক্ষ্মী দেবী");
            EditProposalDtos.ProposedChanges changes = new EditProposalDtos.ProposedChanges(
                    grandmother.getOriginalName(),
                    updatedNames,
                    grandmother.getGender(),
                    grandmother.getDateOfBirth(),
                    "Known across the family for her mango pickle, Carnatic music, and traditional kolam art."
            );
            proposal.setProposedChangesJson(objectMapper.writeValueAsString(changes));
            editProposalRepository.save(proposal);
        } catch (Exception ignored) {
        }

        auditService.log(tree.getId(), owner.getId(), owner.getEmail(), "TREE_CREATED", "FAMILY_TREE",
                String.valueOf(tree.getId()), "Seeded demo family tree", null);
    }

    private Person createPerson(Long treeId, String name, Map<String, String> localizedNames,
                                Gender gender, LocalDate dob, String notes, Long creatorId) {
        Person p = new Person();
        p.setTreeId(treeId);
        p.setOriginalName(name);
        p.setLocalizedNames(localizedNames);
        p.setGender(gender);
        p.setDateOfBirth(dob);
        p.setNotes(notes);
        p.setCreatedByUserId(creatorId);
        return personRepository.save(p);
    }

    private void link(Long treeId, Long a, Long b, RelationType type, Long creatorId) {
        Relationship r = new Relationship();
        r.setTreeId(treeId);
        if (type == RelationType.SPOUSE || type == RelationType.SIBLING || type == RelationType.COUSIN) {
            r.setPersonAId(Math.min(a, b));
            r.setPersonBId(Math.max(a, b));
        } else {
            r.setPersonAId(a);
            r.setPersonBId(b);
        }
        r.setRelationType(type);
        r.setCreatedByUserId(creatorId);
        relationshipRepository.save(r);
    }
}
