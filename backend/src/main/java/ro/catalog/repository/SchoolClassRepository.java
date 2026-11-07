package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.catalog.model.SchoolClass;

import java.util.List;
import java.util.Optional;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Integer> {

    // classes that have students in the given school year, 9th grade first
    @Query("""
            SELECT c FROM SchoolClass c
            WHERE c.startYear <= :year AND c.endYear > :year
            ORDER BY c.startYear DESC, c.section
            """)
    List<SchoolClass> findActiveIn(@Param("year") int year);

    boolean existsBySectionAndStartYear(String section, Integer startYear);

    List<SchoolClass> findByHomeroomTeacherId(Integer teacherId);

    Optional<SchoolClass> findBySectionAndStartYear(String section, Integer startYear);
}
