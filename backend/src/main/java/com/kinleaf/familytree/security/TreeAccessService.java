package com.kinleaf.familytree.security;

import com.kinleaf.familytree.exception.ForbiddenException;
import com.kinleaf.familytree.exception.NotFoundException;
import com.kinleaf.familytree.model.FamilyTree;
import com.kinleaf.familytree.model.Person;
import com.kinleaf.familytree.model.TreeMember;
import com.kinleaf.familytree.model.TreeRole;
import com.kinleaf.familytree.repository.FamilyTreeRepository;
import com.kinleaf.familytree.repository.PersonRepository;
import com.kinleaf.familytree.repository.TreeMemberRepository;
import org.springframework.stereotype.Service;

@Service
public class TreeAccessService {

    private final TreeMemberRepository treeMemberRepository;
    private final FamilyTreeRepository familyTreeRepository;
    private final PersonRepository personRepository;

    public TreeAccessService(TreeMemberRepository treeMemberRepository,
                             FamilyTreeRepository familyTreeRepository,
                             PersonRepository personRepository) {
        this.treeMemberRepository = treeMemberRepository;
        this.familyTreeRepository = familyTreeRepository;
        this.personRepository = personRepository;
    }

    public TreeMember requireMember(Long treeId, Long userId) {
        return treeMemberRepository.findByTreeIdAndUserId(treeId, userId)
                .orElseThrow(() -> new ForbiddenException("You do not have access to this family tree."));
    }

    public TreeMember requireEditorOrOwner(Long treeId, Long userId) {
        TreeMember member = requireMember(treeId, userId);
        if (member.getRole() == TreeRole.VIEWER) {
            throw new ForbiddenException("Viewers have read-only access to this family tree.");
        }
        return member;
    }

    public TreeMember requireOwner(Long treeId, Long userId) {
        TreeMember member = requireMember(treeId, userId);
        if (member.getRole() != TreeRole.OWNER) {
            throw new ForbiddenException("Only a tree owner can perform this action.");
        }
        return member;
    }

    public FamilyTree requireTreeExists(Long treeId) {
        return familyTreeRepository.findById(treeId)
                .orElseThrow(() -> new NotFoundException("Family tree not found."));
    }

    public Person requirePersonInTree(Long treeId, Long personId) {
        return personRepository.findByIdAndTreeId(personId, treeId)
                .orElseThrow(() -> new NotFoundException("Person not found in this family tree."));
    }
}
