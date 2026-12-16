package com.kinleaf.familytree.repository;

import com.kinleaf.familytree.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PersonRepository extends JpaRepository<Person, Long> {
    List<Person> findAllByTreeIdOrderByCreatedAtAsc(Long treeId);
    Optional<Person> findByIdAndTreeId(Long id, Long treeId);
    long countByTreeId(Long treeId);
}
