package br.com.teach3035.courses.repository;

import java.time.LocalDate;

public record EnrollmentDetails(Long id, String studentName, String courseName, LocalDate enrollmentDate) {}
