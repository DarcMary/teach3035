package br.com.teach3035.courses.model;

import org.hibernate.annotations.Check;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "courses")
@Check(constraints = "workload_hours > 0")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Informe o nome.")
    @Size(max = 255, message = "O nome deve ter até 255 caracteres.")
    @Column(nullable = false, unique = true)
    private String name;

    @NotBlank(message = "Informe a descrição.")
    @Size(max = 2000, message = "A descrição deve ter até 2000 caracteres.")
    @Column(nullable = false, length = 2000)
    private String description;

    @Positive(message = "A carga horária deve ser positiva.")
    @Column(nullable = false)
    private int workloadHours;

    protected Course() {}

    public Course(String name, String description, int workloadHours) {
        update(name, description, workloadHours);
    }

    public void update(String name, String description, int workloadHours) {
        this.name = name;
        this.description = description;
        this.workloadHours = workloadHours;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getWorkloadHours() { return workloadHours; }
}
