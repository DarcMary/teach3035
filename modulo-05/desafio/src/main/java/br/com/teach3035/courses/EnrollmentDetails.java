package br.com.teach3035.courses;

import java.time.LocalDate;

public record EnrollmentDetails(String studentName, String courseName, LocalDate enrollmentDate) {}
