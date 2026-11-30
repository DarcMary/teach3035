package br.com.teach3035.courses.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.teach3035.courses.model.Course;
import br.com.teach3035.courses.model.Enrollment;
import br.com.teach3035.courses.model.Student;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    @Query(value = """
            select new br.com.teach3035.courses.repository.EnrollmentDetails(e.id, s.name, c.name, e.enrollmentDate)
            from Enrollment e join e.student s join e.course c
            order by e.enrollmentDate desc, e.id desc
            """, countQuery = "select count(e) from Enrollment e")
    Page<EnrollmentDetails> listDetails(Pageable pageable);

    boolean existsByStudentAndCourse(Student student, Course course);

    boolean existsByStudent(Student student);

    boolean existsByCourse(Course course);
}
