package br.com.teach3035.courses.model;

import java.time.LocalDate;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "students")
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Informe o nome.")
    @Size(max = 255, message = "O nome deve ter até 255 caracteres.")
    @Column(nullable = false)
    private String name;

    @NotBlank(message = "Informe um e-mail válido.")
    @Pattern(regexp = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+", message = "Informe um e-mail válido.")
    @Size(max = 255, message = "O e-mail deve ter até 255 caracteres.")
    @Column(nullable = false, unique = true)
    private String email;

    @NotNull(message = "Informe a data de nascimento.")
    @PastOrPresent(message = "A data de nascimento não pode estar no futuro.")
    @Column(nullable = false)
    private LocalDate birthDate;

    protected Student() {}

    public Student(String name, String email, LocalDate birthDate) {
        update(name, email, birthDate);
    }

    public void update(String name, String email, LocalDate birthDate) {
        this.name = name;
        this.email = email;
        this.birthDate = birthDate;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public LocalDate getBirthDate() { return birthDate; }
}
