package com.academic.studentdetailsmodify.student.repository;

import java.util.List;
import java.util.Optional;

import com.academic.studentdetailsmodify.student.entity.Student;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmailIgnoreCase(String email);

    Optional<Student> findByGoogleSubject(String googleSubject);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByRollNumberAndIdNot(String rollNumber, Long id);

    @Override
    @EntityGraph(attributePaths = {"domain", "specialisation", "placement"})
    Optional<Student> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"domain", "specialisation", "placement"})
    List<Student> findAll(Sort sort);
}
