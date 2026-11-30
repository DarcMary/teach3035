package br.com.teach3035.courses.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import br.com.teach3035.courses.PostgresTest;
import br.com.teach3035.courses.model.Course;
import br.com.teach3035.courses.model.Enrollment;
import br.com.teach3035.courses.model.Student;
import br.com.teach3035.courses.repository.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(ValidationAutoConfiguration.class)
@Import(SchoolService.class)
class SchoolServiceTest extends PostgresTest {
    private static final LocalDate BIRTH = LocalDate.of(2000, 1, 1);

    @Autowired SchoolService school;
    @Autowired StudentRepository students;
    @Autowired CourseRepository courses;
    @Autowired EnrollmentRepository enrollments;

    @Test
    void findsStudentsAndCoursesIgnoringCase() {
        var student = school.registerStudent("Ana", "Ana@Example.org", BIRTH);
        var course = school.registerCourse("Java Básico", "Introdução à linguagem", 40);

        assertThat(student.getEmail()).isEqualTo("ana@example.org");
        assertThat(school.findStudentByEmail("ANA@EXAMPLE.ORG")).contains(student);
        assertThat(school.searchCourses("JAVA", 0)).containsExactly(course);
    }

    @Test
    void rejectsInvalidAndRepeatedData() {
        school.registerStudent("Ana", "ana@example.org", BIRTH);
        school.registerCourse("Java", "Introdução", 40);

        assertThatThrownBy(() -> school.registerStudent("Ana", "ANA@example.org", BIRTH))
                .hasMessage("Já existe um aluno com esse e-mail.");
        assertThatThrownBy(() -> school.registerStudent("Leo", "sem-arroba", BIRTH))
                .hasMessage("Informe um e-mail válido.");
        assertThatThrownBy(() -> school.registerStudent("Leo", "leo@example.org", LocalDate.now().plusDays(1)))
                .hasMessage("A data de nascimento não pode estar no futuro.");
        assertThatThrownBy(() -> school.registerStudent("Leo", "leo@example.org", LocalDate.of(1, 1, 1)))
                .hasMessage("Informe uma data de nascimento válida.");
        assertThatThrownBy(() -> school.registerCourse("JAVA", "Outro", 10))
                .hasMessage("Já existe um curso com esse nome.");
        assertThatThrownBy(() -> school.registerCourse("SQL", "Consultas", 0))
                .hasMessage("A carga horária deve ser positiva.");
        assertThat(students.count()).isEqualTo(1);
        assertThat(courses.count()).isEqualTo(1);
    }

    @Test
    void editsStudentsAndCourses() {
        var ana = school.registerStudent("Ana", "ana@example.org", BIRTH);
        school.registerStudent("Leo", "leo@example.org", BIRTH);
        var java = school.registerCourse("Java", "Introdução", 40);

        school.updateStudent(ana.getId(), "Ana Maria", "ANA@example.org", BIRTH);
        school.updateCourse(java.getId(), "java", "Avançado", 60);

        assertThat(school.findStudent(ana.getId()).getName()).isEqualTo("Ana Maria");
        assertThat(school.findCourse(java.getId()).getWorkloadHours()).isEqualTo(60);
        assertThatThrownBy(() -> school.updateStudent(ana.getId(), "Ana", "leo@example.org", BIRTH))
                .hasMessage("Já existe um aluno com esse e-mail.");
        assertThat(school.findStudent(ana.getId()).getEmail()).isEqualTo("ana@example.org");
    }

    @Test
    void enrollsCancelsAndOnlyThenDeletes() {
        var ana = school.registerStudent("Ana", "ana@example.org", BIRTH);
        var java = school.registerCourse("Java", "Introdução", 40);
        school.enroll(ana.getId(), java.getId());

        var row = school.listEnrollments(0).getContent().getFirst();
        assertThat(row.studentName()).isEqualTo("Ana");
        assertThat(row.courseName()).isEqualTo("Java");
        assertThatThrownBy(() -> school.enroll(ana.getId(), java.getId()))
                .hasMessage("Esse aluno já está matriculado nesse curso.");
        assertThatThrownBy(() -> school.deleteStudent(ana.getId())).hasMessageContaining("tem matrículas");
        assertThatThrownBy(() -> school.deleteCourse(java.getId())).hasMessageContaining("tem matrículas");

        school.cancelEnrollment(row.id());
        school.deleteStudent(ana.getId());
        school.deleteCourse(java.getId());

        assertThat(students.count()).isZero();
        assertThat(courses.count()).isZero();
    }

    @Test
    void databaseRejectsDuplicateEnrollment() {
        var student = students.save(new Student("Ana", "ana@example.org", BIRTH));
        var course = courses.save(new Course("Java", "Introdução", 40));
        enrollments.saveAndFlush(new Enrollment(student, course, BIRTH));

        assertThatThrownBy(() -> enrollments.saveAndFlush(new Enrollment(student, course, BIRTH)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void paginatesListings() {
        for (int i = 10; i < 21; i++) {
            school.registerCourse("Curso " + i, "Descrição", 10);
        }

        assertThat(school.listCourses(0).getContent()).hasSize(10);
        assertThat(school.listCourses(1).getContent()).extracting(Course::getName).containsExactly("Curso 20");
        assertThat(school.engagementReport(1).getContent()).extracting(CourseEngagement::getCourseName)
                .containsExactly("Curso 20");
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

        var report = courses.findEngagement(date.minusDays(29), date, PageRequest.of(0, 10)).getContent();

        assertThat(report).extracting(CourseEngagement::getCourseName).containsExactly("Java", "SQL");
        assertThat(report.get(0).getTotalStudents()).isEqualTo(2);
        assertThat(report.get(0).getAverageAge()).isEqualByComparingTo(new BigDecimal("25.5"));
        assertThat(report.get(0).getRecentEnrollments()).isEqualTo(1);
        assertThat(report.get(1).getTotalStudents()).isZero();
        assertThat(report.get(1).getAverageAge()).isNull();
        assertThat(report.get(1).getRecentEnrollments()).isZero();
    }
}
