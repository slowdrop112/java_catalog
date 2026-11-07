package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.catalog.model.Student;

import java.util.List;

// Spring generates the implementation: findAll, findById, save, count, ... plus the methods declared here
public interface StudentRepository extends JpaRepository<Student, Integer> {

    boolean existsByRegistrationNumber(String registrationNumber);

    // JPQL: queries entity classes and fields (Student, lastName), not tables and columns
    @Query("""
            SELECT s FROM Student s
            WHERE LOWER(s.firstName) LIKE LOWER(CONCAT('%', :text, '%'))
               OR LOWER(s.lastName) LIKE LOWER(CONCAT('%', :text, '%'))
               OR s.registrationNumber LIKE CONCAT('%', :text, '%')
            ORDER BY s.lastName, s.firstName
            """)
    List<Student> search(@Param("text") String text);
}
