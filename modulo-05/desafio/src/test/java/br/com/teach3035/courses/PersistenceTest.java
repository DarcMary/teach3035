package br.com.teach3035.courses;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/course_control_test}",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PersistenceTest {
    @Autowired StudentRepository students;
    @Autowired CourseRepository courses;
    @Autowired EnrollmentRepository enrollments;

    @Test
    void findsStudentsAndCoursesIgnoringCase() {
        var student = students.save(new Student("Ana", "ana@example.org", LocalDate.of(2000, 1, 1)));
        var course = courses.save(new Course("Java Básico", "Introdução à linguagem", 40));

        assertThat(students.findByEmailIgnoreCase("ANA@EXAMPLE.ORG")).contains(student);
        assertThat(courses.findByNameContainingIgnoreCaseOrderByName("JAVA")).containsExactly(course);
    }

    @Test
    void listsEnrollmentNamesAndRejectsDuplicates() {
        var student = students.save(new Student("Ana", "ana@example.org", LocalDate.of(2000, 1, 1)));
        var course = courses.save(new Course("Java", "Introdução à linguagem", 40));
        var date = LocalDate.of(2026, 1, 1);
        enrollments.saveAndFlush(new Enrollment(student, course, date));

        assertThat(enrollments.listDetails()).containsExactly(new EnrollmentDetails("Ana", "Java", date));
        assertThatThrownBy(() -> enrollments.saveAndFlush(new Enrollment(student, course, date)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
