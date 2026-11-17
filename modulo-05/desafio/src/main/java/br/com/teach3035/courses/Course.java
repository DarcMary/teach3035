package br.com.teach3035.courses;

import jakarta.persistence.*;

@Entity
@Table(name = "courses")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private int workloadHours;

    protected Course() {}

    public Course(String name, String description, int workloadHours) {
        this.name = name;
        this.description = description;
        this.workloadHours = workloadHours;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getWorkloadHours() { return workloadHours; }
}
