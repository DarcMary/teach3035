package br.com.teach3035.courses.repository;

import java.math.BigDecimal;

public interface CourseEngagement {
    String getCourseName();
    long getTotalStudents();
    BigDecimal getAverageAge();
    long getRecentEnrollments();
}
