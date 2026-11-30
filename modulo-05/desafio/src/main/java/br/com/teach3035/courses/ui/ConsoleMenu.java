package br.com.teach3035.courses.ui;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Scanner;
import java.util.function.Consumer;
import java.util.function.IntFunction;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

import br.com.teach3035.courses.model.Course;
import br.com.teach3035.courses.model.Student;
import br.com.teach3035.courses.service.SchoolService;

@Component
public class ConsoleMenu {
    private final SchoolService school;

    public ConsoleMenu(SchoolService school) {
        this.school = school;
    }

    public void run() {
        try (var input = new Scanner(System.in)) {
            while (true) {
                System.out.println("""

                        Controle de cursos
                         1. Cadastrar aluno
                         2. Listar alunos
                         3. Buscar aluno por e-mail
                         4. Cadastrar curso
                         5. Listar cursos
                         6. Buscar curso por nome
                         7. Realizar matrícula
                         8. Listar matrículas
                         9. Relatório de engajamento
                        10. Editar aluno
                        11. Excluir aluno
                        12. Editar curso
                        13. Excluir curso
                        14. Cancelar matrícula
                         0. Sair""");
                try {
                    switch (read(input, "Opção")) {
                        case "0" -> { return; }
                        case "1" -> registerStudent(input);
                        case "2" -> show(input, school::listStudents, this::printStudent);
                        case "3" -> school.findStudentByEmail(required(input, "E-mail"))
                                .ifPresentOrElse(this::printStudent, () -> System.out.println("Aluno não encontrado."));
                        case "4" -> registerCourse(input);
                        case "5" -> show(input, school::listCourses, this::printCourse);
                        case "6" -> searchCourses(input);
                        case "7" -> enroll(input);
                        case "8" -> show(input, school::listEnrollments, row -> System.out.printf("%d | %s | %s | %s%n",
                                row.id(), row.studentName(), row.courseName(), row.enrollmentDate()));
                        case "9" -> showEngagementReport(input);
                        case "10" -> editStudent(input);
                        case "11" -> delete(input, "ID do aluno", school::deleteStudent, "Aluno excluído.");
                        case "12" -> editCourse(input);
                        case "13" -> delete(input, "ID do curso", school::deleteCourse, "Curso excluído.");
                        case "14" -> delete(input, "ID da matrícula", school::cancelEnrollment, "Matrícula cancelada.");
                        default -> System.out.println("Opção inválida.");
                    }
                } catch (EndOfInput ex) {
                    return;
                } catch (NumberFormatException ex) {
                    System.out.println("Informe um número inteiro válido.");
                } catch (DateTimeParseException ex) {
                    System.out.println("Informe uma data válida no formato AAAA-MM-DD.");
                } catch (IllegalArgumentException ex) {
                    System.out.println(ex.getMessage());
                } catch (DataIntegrityViolationException ex) {
                    System.out.println("Não foi possível concluir: os dados violam uma restrição do banco.");
                } catch (DataAccessException | TransactionException ex) {
                    System.out.println("Falha ao acessar o banco de dados. Verifique a conexão e tente novamente.");
                }
            }
        }
    }

    private void registerStudent(Scanner input) {
        String name = required(input, "Nome");
        String email = required(input, "E-mail");
        LocalDate birthDate = LocalDate.parse(read(input, "Nascimento (AAAA-MM-DD)"));
        Student student = school.registerStudent(name, email, birthDate);
        System.out.printf("Aluno cadastrado com ID %d.%n", student.getId());
    }

    private void editStudent(Scanner input) {
        long id = readId(input, "ID do aluno");
        Student current = school.findStudent(id);
        System.out.println("Deixe em branco para manter o valor atual.");
        String name = keep(input, "Nome", current.getName());
        String email = keep(input, "E-mail", current.getEmail());
        LocalDate birthDate = LocalDate.parse(keep(input, "Nascimento", current.getBirthDate().toString()));
        school.updateStudent(id, name, email, birthDate);
        System.out.println("Aluno atualizado.");
    }

    private void registerCourse(Scanner input) {
        String name = required(input, "Nome");
        String description = required(input, "Descrição");
        int hours = Integer.parseInt(read(input, "Carga horária"));
        Course course = school.registerCourse(name, description, hours);
        System.out.printf("Curso cadastrado com ID %d.%n", course.getId());
    }

    private void editCourse(Scanner input) {
        long id = readId(input, "ID do curso");
        Course current = school.findCourse(id);
        System.out.println("Deixe em branco para manter o valor atual.");
        String name = keep(input, "Nome", current.getName());
        String description = keep(input, "Descrição", current.getDescription());
        int hours = Integer.parseInt(keep(input, "Carga horária", String.valueOf(current.getWorkloadHours())));
        school.updateCourse(id, name, description, hours);
        System.out.println("Curso atualizado.");
    }

    private void searchCourses(Scanner input) {
        String name = required(input, "Nome ou parte do nome");
        show(input, page -> school.searchCourses(name, page), this::printCourse);
    }

    private void enroll(Scanner input) {
        long studentId = readId(input, "ID do aluno");
        long courseId = readId(input, "ID do curso");
        school.enroll(studentId, courseId);
        System.out.println("Matrícula realizada.");
    }

    private void delete(Scanner input, String label, Consumer<Long> action, String success) {
        long id = readId(input, label);
        if (!read(input, "Confirmar? (s/N)").equalsIgnoreCase("s")) {
            System.out.println("Operação cancelada.");
            return;
        }
        action.accept(id);
        System.out.println(success);
    }

    private void showEngagementReport(Scanner input) {
        show(input, school::engagementReport, row -> {
            String averageAge = row.getAverageAge() == null
                    ? "sem matrículas"
                    : String.format(Locale.forLanguageTag("pt-BR"), "%.2f anos", row.getAverageAge());
            System.out.printf("%s | Alunos: %d | Média de idade: %s | Matrículas nos últimos 30 dias: %d%n",
                    row.getCourseName(), row.getTotalStudents(), averageAge, row.getRecentEnrollments());
        });
    }

    private <T> void show(Scanner input, IntFunction<Page<T>> fetch, Consumer<T> printer) {
        for (int number = 0; ; number++) {
            Page<T> page = fetch.apply(number);
            if (number == 0 && page.isEmpty()) {
                System.out.println("Nenhum registro encontrado.");
            }
            page.forEach(printer);
            if (!page.hasNext() || read(input, "Enter para ver mais ou 0 para voltar").equals("0")) {
                return;
            }
        }
    }

    private String read(Scanner input, String label) {
        System.out.print(label + ": ");
        if (!input.hasNextLine()) {
            throw new EndOfInput();
        }
        return input.nextLine().strip();
    }

    private String required(Scanner input, String label) {
        String value = read(input, label);
        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " é obrigatório.");
        }
        return value;
    }

    private String keep(Scanner input, String label, String current) {
        String value = read(input, label + " [" + current + "]");
        return value.isEmpty() ? current : value;
    }

    private long readId(Scanner input, String label) {
        return Long.parseLong(read(input, label));
    }

    private void printStudent(Student student) {
        System.out.printf("%d | %s | %s | %s%n", student.getId(), student.getName(),
                student.getEmail(), student.getBirthDate());
    }

    private void printCourse(Course course) {
        System.out.printf("%d | %s | %dh | %s%n", course.getId(), course.getName(),
                course.getWorkloadHours(), course.getDescription());
    }

    private static class EndOfInput extends RuntimeException {}
}
