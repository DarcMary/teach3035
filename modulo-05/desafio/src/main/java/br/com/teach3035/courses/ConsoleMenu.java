package br.com.teach3035.courses;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.function.Consumer;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

@Component
class ConsoleMenu {
    private final StudentRepository students;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;

    ConsoleMenu(StudentRepository students, CourseRepository courses, EnrollmentRepository enrollments) {
        this.students = students;
        this.courses = courses;
        this.enrollments = enrollments;
    }

    void run() {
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
                        0. Sair""");
                try {
                    switch (read(input, "Opção")) {
                        case "0" -> { return; }
                        case "1" -> registerStudent(input);
                        case "2" -> show(students.findAll(Sort.by("name", "id")), this::printStudent);
                        case "3" -> students.findByEmailIgnoreCase(required(input, "E-mail", 255))
                                .ifPresentOrElse(this::printStudent, () -> System.out.println("Aluno não encontrado."));
                        case "4" -> registerCourse(input);
                        case "5" -> show(courses.findAll(Sort.by("name", "id")), this::printCourse);
                        case "6" -> show(courses.findByNameContainingIgnoreCaseOrderByName(
                                required(input, "Nome ou parte do nome", 255)), this::printCourse);
                        case "7" -> enroll(input);
                        case "8" -> show(enrollments.listDetails(), row -> System.out.printf("%s | %s | %s%n",
                                row.studentName(), row.courseName(), row.enrollmentDate()));
                        case "9" -> showEngagementReport();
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
                    System.out.println("Não foi possível salvar: os dados violam uma restrição do banco.");
                } catch (DataAccessException | TransactionException ex) {
                    System.out.println("Falha ao acessar o banco de dados. Verifique a conexão e tente novamente.");
                }
            }
        }
    }

    private void registerStudent(Scanner input) {
        String name = required(input, "Nome", 255);
        String email = required(input, "E-mail", 255).toLowerCase(Locale.ROOT);
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
        if (students.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Já existe um aluno com esse e-mail.");
        }
        LocalDate birthDate = LocalDate.parse(read(input, "Nascimento (AAAA-MM-DD)"));
        if (birthDate.getYear() < 1 || birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Informe uma data de nascimento válida.");
        }
        Student student = students.save(new Student(name, email, birthDate));
        System.out.printf("Aluno cadastrado com ID %d.%n", student.getId());
    }

    private void registerCourse(Scanner input) {
        String name = required(input, "Nome", 255);
        String description = required(input, "Descrição", 2000);
        int hours = Integer.parseInt(read(input, "Carga horária"));
        if (hours <= 0) {
            throw new IllegalArgumentException("A carga horária deve ser positiva.");
        }
        Course course = courses.save(new Course(name, description, hours));
        System.out.printf("Curso cadastrado com ID %d.%n", course.getId());
    }

    private void enroll(Scanner input) {
        long studentId = Long.parseLong(read(input, "ID do aluno"));
        Student student = students.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado."));
        long courseId = Long.parseLong(read(input, "ID do curso"));
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Curso não encontrado."));
        if (enrollments.existsByStudentAndCourse(student, course)) {
            throw new IllegalArgumentException("Esse aluno já está matriculado nesse curso.");
        }
        enrollments.save(new Enrollment(student, course, LocalDate.now()));
        System.out.println("Matrícula realizada.");
    }

    private void showEngagementReport() {
        LocalDate today = LocalDate.now();
        show(courses.findEngagement(today.minusDays(29), today), row -> {
            String averageAge = row.getAverageAge() == null
                    ? "sem matrículas"
                    : String.format(Locale.forLanguageTag("pt-BR"), "%.2f anos", row.getAverageAge());
            System.out.printf("%s | Alunos: %d | Média de idade: %s | Matrículas nos últimos 30 dias: %d%n",
                    row.getCourseName(), row.getTotalStudents(), averageAge, row.getRecentEnrollments());
        });
    }

    private String read(Scanner input, String label) {
        System.out.print(label + ": ");
        if (!input.hasNextLine()) {
            throw new EndOfInput();
        }
        return input.nextLine().strip();
    }

    private String required(Scanner input, String label, int maxLength) {
        String value = read(input, label);
        if (value.isEmpty() || value.length() > maxLength) {
            throw new IllegalArgumentException(label + " deve ter entre 1 e " + maxLength + " caracteres.");
        }
        return value;
    }

    private <T> void show(List<T> rows, Consumer<T> printer) {
        if (rows.isEmpty()) {
            System.out.println("Nenhum registro encontrado.");
        }
        rows.forEach(printer);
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
