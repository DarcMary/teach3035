package br.com.teach3035.courses.service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.teach3035.courses.model.Course;
import br.com.teach3035.courses.model.Enrollment;
import br.com.teach3035.courses.model.Student;
import br.com.teach3035.courses.repository.*;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/** Regras de negócio. Entradas recusadas lançam IllegalArgumentException com a mensagem para o usuário. */
@Service
@Transactional
public class SchoolService {
    static final int MAX_AGE_YEARS = 120;
    private static final int PAGE_SIZE = 10;

    private final StudentRepository students;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final Validator validator;

    public SchoolService(StudentRepository students, CourseRepository courses,
                         EnrollmentRepository enrollments, Validator validator) {
        this.students = students;
        this.courses = courses;
        this.enrollments = enrollments;
        this.validator = validator;
    }

    public Student registerStudent(String name, String email, LocalDate birthDate) {
        String normalized = normalize(email);
        Student student = validStudent(name, normalized, birthDate);
        requireFreeEmail(normalized);
        return students.save(student);
    }

    public void updateStudent(long id, String name, String email, LocalDate birthDate) {
        Student student = findStudent(id);
        String normalized = normalize(email);
        validStudent(name, normalized, birthDate);
        if (!student.getEmail().equalsIgnoreCase(normalized)) {
            requireFreeEmail(normalized);
        }
        student.update(name, normalized, birthDate);
    }

    public void deleteStudent(long id) {
        Student student = findStudent(id);
        if (enrollments.existsByStudent(student)) {
            throw new IllegalArgumentException("O aluno tem matrículas. Cancele-as antes de excluir.");
        }
        students.delete(student);
    }

    public Course registerCourse(String name, String description, int workloadHours) {
        Course course = validate(new Course(name, description, workloadHours));
        requireFreeCourseName(name);
        return courses.save(course);
    }

    public void updateCourse(long id, String name, String description, int workloadHours) {
        Course course = findCourse(id);
        validate(new Course(name, description, workloadHours));
        if (!course.getName().equalsIgnoreCase(name)) {
            requireFreeCourseName(name);
        }
        course.update(name, description, workloadHours);
    }

    public void deleteCourse(long id) {
        Course course = findCourse(id);
        if (enrollments.existsByCourse(course)) {
            throw new IllegalArgumentException("O curso tem matrículas. Cancele-as antes de excluir.");
        }
        courses.delete(course);
    }

    public void enroll(long studentId, long courseId) {
        Student student = findStudent(studentId);
        Course course = findCourse(courseId);
        if (enrollments.existsByStudentAndCourse(student, course)) {
            throw new IllegalArgumentException("Esse aluno já está matriculado nesse curso.");
        }
        enrollments.save(new Enrollment(student, course, LocalDate.now()));
    }

    public void cancelEnrollment(long id) {
        Enrollment enrollment = enrollments.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Matrícula não encontrada."));
        enrollments.delete(enrollment);
    }

    @Transactional(readOnly = true)
    public Student findStudent(long id) {
        return students.findById(id).orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado."));
    }

    @Transactional(readOnly = true)
    public Course findCourse(long id) {
        return courses.findById(id).orElseThrow(() -> new IllegalArgumentException("Curso não encontrado."));
    }

    @Transactional(readOnly = true)
    public Optional<Student> findStudentByEmail(String email) {
        return students.findByEmailIgnoreCase(email);
    }

    @Transactional(readOnly = true)
    public Page<Student> listStudents(int page) {
        return students.findAll(byName(page));
    }

    @Transactional(readOnly = true)
    public Page<Course> listCourses(int page) {
        return courses.findAll(byName(page));
    }

    @Transactional(readOnly = true)
    public Page<Course> searchCourses(String name, int page) {
        return courses.findByNameContainingIgnoreCase(name, byName(page));
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentDetails> listEnrollments(int page) {
        return enrollments.listDetails(PageRequest.of(page, PAGE_SIZE));
    }

    /** Os últimos 30 dias incluem hoje. */
    @Transactional(readOnly = true)
    public Page<CourseEngagement> engagementReport(int page) {
        LocalDate today = LocalDate.now();
        Pageable pageable = PageRequest.of(page, PAGE_SIZE);
        return courses.findEngagement(today.minusDays(29), today, pageable);
    }

    private Pageable byName(int page) {
        return PageRequest.of(page, PAGE_SIZE, Sort.by("name", "id"));
    }

    private String normalize(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private Student validStudent(String name, String email, LocalDate birthDate) {
        Student student = validate(new Student(name, email, birthDate));
        if (birthDate.isBefore(LocalDate.now().minusYears(MAX_AGE_YEARS))) {
            throw new IllegalArgumentException("Informe uma data de nascimento válida.");
        }
        return student;
    }

    private <T> T validate(T entity) {
        var violation = validator.validate(entity).stream().map(ConstraintViolation::getMessage).sorted().findFirst();
        if (violation.isPresent()) {
            throw new IllegalArgumentException(violation.get());
        }
        return entity;
    }

    private void requireFreeEmail(String email) {
        if (students.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Já existe um aluno com esse e-mail.");
        }
    }

    private void requireFreeCourseName(String name) {
        if (courses.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Já existe um curso com esse nome.");
        }
    }
}
