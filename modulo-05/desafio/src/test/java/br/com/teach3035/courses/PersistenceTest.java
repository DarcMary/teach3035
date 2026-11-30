package br.com.teach3035.courses;

import java.math.BigDecimal;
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
        assertThat(students.existsByEmailIgnoreCase("ANA@EXAMPLE.ORG")).isTrue();
        assertThat(students.existsByEmailIgnoreCase("leo@example.org")).isFalse();
    }

    @Test
    void listsEnrollmentNamesAndRejectsDuplicates() {
        var student = students.save(new Student("Ana", "ana@example.org", LocalDate.of(2000, 1, 1)));
        var course = courses.save(new Course("Java", "Introdução à linguagem", 40));
        var date = LocalDate.of(2026, 1, 1);
        assertThat(enrollments.existsByStudentAndCourse(student, course)).isFalse();
        enrollments.saveAndFlush(new Enrollment(student, course, date));
        assertThat(enrollments.existsByStudentAndCourse(student, course)).isTrue();

        assertThat(enrollments.listDetails()).containsExactly(new EnrollmentDetails("Ana", "Java", date));
        assertThatThrownBy(() -> enrollments.saveAndFlush(new Enrollment(student, course, date)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void reportsEngagementForEveryCourse() {
        var date = LocalDate.of(2026, 11, 16);
        var ana = students.save(new Student("Ana", "ana@example.org", LocalDate.of(2000, 11, 16)));
        var leo = students.save(new Student("Leo", "leo@example.org", LocalDate.of(2000, 11, 17)));
        var java = courses.save(new Course("Java", "Introdução à linguagem", 40));
        courses.save(new Course("SQL", "Consultas relacionais", 20));
        enrollments.save(new Enrollment(ana, java, date.minusDays(29)));
        enrollments.save(new Enrollment(leo, java, date.minusDays(30)));
        enrollments.flush();

        var report = courses.findEngagement(date.minusDays(29), date);
        assertThat(report).extracting(CourseEngagement::getCourseName).containsExactly("Java", "SQL");
        assertThat(report.get(0).getTotalStudents()).isEqualTo(2);
        assertThat(report.get(0).getAverageAge()).isEqualByComparingTo(new BigDecimal("25.5"));
        assertThat(report.get(0).getRecentEnrollments()).isEqualTo(1);
        assertThat(report.get(1).getTotalStudents()).isZero();
        assertThat(report.get(1).getAverageAge()).isNull();
        assertThat(report.get(1).getRecentEnrollments()).isZero();
    }
}
