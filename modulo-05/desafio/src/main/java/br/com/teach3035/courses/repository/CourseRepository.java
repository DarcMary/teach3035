package br.com.teach3035.courses.repository;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.teach3035.courses.model.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Page<Course> findByNameContainingIgnoreCase(String name, Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    @Query(value = """
            select c.name as "courseName",
                   count(e.id) as "totalStudents",
                   avg(extract(year from age(cast(:reportDate as date), s.birth_date))) as "averageAge",
                   count(e.id) filter (where e.enrollment_date between :startDate and :reportDate)
                       as "recentEnrollments"
            from courses c
            left join enrollments e on e.course_id = c.id
            left join students s on s.id = e.student_id
            group by c.id, c.name
            order by c.name, c.id
            """, countQuery = "select count(*) from courses", nativeQuery = true)
    Page<CourseEngagement> findEngagement(@Param("startDate") LocalDate startDate,
                                          @Param("reportDate") LocalDate reportDate,
                                          Pageable pageable);
}
