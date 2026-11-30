package br.com.teach3035.courses;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    @Query("""
            select new br.com.teach3035.courses.EnrollmentDetails(s.name, c.name, e.enrollmentDate)
            from Enrollment e join e.student s join e.course c
            order by e.enrollmentDate desc, e.id desc
            """)
    List<EnrollmentDetails> listDetails();

    boolean existsByStudentAndCourse(Student student, Course course);
}
