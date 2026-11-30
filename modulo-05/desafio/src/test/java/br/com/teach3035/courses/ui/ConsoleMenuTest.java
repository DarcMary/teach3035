package br.com.teach3035.courses.ui;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.CannotCreateTransactionException;

import br.com.teach3035.courses.model.Course;
import br.com.teach3035.courses.model.Student;
import br.com.teach3035.courses.service.SchoolService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ConsoleMenuTest {
    private final SchoolService school = mock(SchoolService.class);

    @Test
    void keepsRunningWhenDatabaseIsUnavailable() {
        when(school.listStudents(0)).thenThrow(new CannotCreateTransactionException("offline"));

        var output = run("2\n2\n0\n");

        assertThat(output.split("Falha ao acessar o banco de dados", -1)).hasSize(3);
    }

    @Test
    void explainsMalformedInput() {
        var output = run("1\nAna\nana@example.org\n01/01/2000\n4\nJava\nIntro\nquarenta\n1\n\n99\n0\n");

        assertThat(output).contains("Informe uma data válida no formato AAAA-MM-DD.",
                "Informe um número inteiro válido.", "Nome é obrigatório.", "Opção inválida.");
        verifyNoInteractions(school);
    }

    @Test
    void showsBusinessRuleMessages() {
        when(school.registerCourse("Java", "Intro", 0))
                .thenThrow(new IllegalArgumentException("A carga horária deve ser positiva."));

        assertThat(run("4\nJava\nIntro\n0\n0\n")).contains("A carga horária deve ser positiva.");
    }

    @Test
    void asksBeforeShowingTheNextPage() {
        var course = new Course("Java", "Intro", 40);
        when(school.listCourses(0)).thenReturn(new PageImpl<>(List.of(course), PageRequest.of(0, 1), 2));

        var output = run("5\n0\n0\n");

        assertThat(output).contains("Enter para ver mais ou 0 para voltar");
        verify(school, never()).listCourses(1);
    }

    @Test
    void deletesOnlyAfterConfirmation() {
        var output = run("11\n1\nn\n0\n");

        assertThat(output).contains("Operação cancelada.");
        verify(school, never()).deleteStudent(anyLong());
    }

    @Test
    void keepsCurrentValuesLeftBlankWhileEditing() {
        var birth = LocalDate.of(2000, 1, 1);
        when(school.findStudent(1L)).thenReturn(new Student("Ana", "ana@example.org", birth));

        run("10\n1\nAna Maria\n\n\n0\n");

        verify(school).updateStudent(1L, "Ana Maria", "ana@example.org", birth);
    }

    private String run(String commands) {
        var originalInput = System.in;
        var originalOutput = System.out;
        var output = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(commands.getBytes()));
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            new ConsoleMenu(school).run();
        } finally {
            System.setIn(originalInput);
            System.setOut(originalOutput);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
