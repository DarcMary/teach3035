package br.com.teach3035.courses.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.teach3035.courses.model.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
