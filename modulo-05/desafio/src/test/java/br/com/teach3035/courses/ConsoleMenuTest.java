package br.com.teach3035.courses;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.CannotCreateTransactionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsoleMenuTest {
    private final StudentRepository students = mock(StudentRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);

    @Test
    void keepsRunningWhenDatabaseIsUnavailable() {
        when(students.findAll(any(Sort.class))).thenThrow(new CannotCreateTransactionException("offline"));

        var output = run("2\n2\n0\n");

        assertThat(output.split("Falha ao acessar o banco de dados", -1)).hasSize(3);
    }

    @Test
    void rejectsRepeatedEmail() {
        when(students.existsByEmailIgnoreCase("ana@example.org")).thenReturn(true);

        var output = run("1\nAna\nAna@Example.org\n0\n");

        assertThat(output).contains("Já existe um aluno com esse e-mail.");
        verify(students, never()).save(any());
    }

    @Test
    void rejectsRepeatedEnrollment() {
        var student = new Student("Ana", "ana@example.org", LocalDate.of(2000, 1, 1));
        var course = new Course("Java", "Introdução à linguagem", 40);
        when(students.findById(1L)).thenReturn(Optional.of(student));
        when(courses.findById(2L)).thenReturn(Optional.of(course));
        when(enrollments.existsByStudentAndCourse(student, course)).thenReturn(true);

        var output = run("7\n1\n2\n0\n");

        assertThat(output).contains("Esse aluno já está matriculado nesse curso.");
        verify(enrollments, never()).save(any());
    }

    private String run(String commands) {
        var originalInput = System.in;
        var originalOutput = System.out;
        var output = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(commands.getBytes()));
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            new ConsoleMenu(students, courses, enrollments).run();
        } finally {
            System.setIn(originalInput);
            System.setOut(originalOutput);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
