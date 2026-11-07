package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.catalog.model.SchoolYear;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SchoolYearRepository extends JpaRepository<SchoolYear, Integer> {

    // the years the daily job still has to close or finalize, oldest first
    List<SchoolYear> findByFinalizedAtIsNullOrderByStartYear();

    // the latest school year that has started by the given date (in the summer break: the one that just ended)
    Optional<SchoolYear> findFirstByStartDateLessThanEqualOrderByStartDateDesc(LocalDate date);

    // the school year that contains a date
    Optional<SchoolYear> findFirstByStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate from, LocalDate to);
}
