package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.catalog.model.Enrollment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Integer> {

    // the student's current class (an open enrollment has no end date)
    Optional<Enrollment> findByStudentIdAndEndDateIsNull(Integer studentId);

    List<Enrollment> findByEndDateIsNull();

    // the students currently in a class
    List<Enrollment> findBySchoolClassIdAndEndDateIsNull(Integer classId);

    // everyone who was ever in a class
    List<Enrollment> findBySchoolClassId(Integer classId);

    // the enrollment that covers a date: started on or before it and not yet ended on it
    @Query("""
            SELECT e FROM Enrollment e
            WHERE e.student.id = :studentId
              AND e.startDate <= :date
              AND (e.endDate IS NULL OR e.endDate > :date)
            """)
    Optional<Enrollment> findCovering(@Param("studentId") Integer studentId, @Param("date") LocalDate date);

    // a student's history, oldest first
    List<Enrollment> findByStudentIdOrderByStartDate(Integer studentId);
}
