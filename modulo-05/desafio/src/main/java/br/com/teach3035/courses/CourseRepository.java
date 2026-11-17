package br.com.teach3035.courses;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByNameContainingIgnoreCaseOrderByName(String name);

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
            """, nativeQuery = true)
    List<CourseEngagement> findEngagement(@Param("startDate") LocalDate startDate,
                                          @Param("reportDate") LocalDate reportDate);
}
