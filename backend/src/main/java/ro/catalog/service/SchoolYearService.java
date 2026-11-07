package ro.catalog.service;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.model.SchoolYear;
import ro.catalog.repository.SchoolYearRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class SchoolYearService {

    private final SchoolYearRepository schoolYears;
    private final Clock clock;

    public SchoolYearService(SchoolYearRepository schoolYears, Clock clock) {
        this.schoolYears = schoolYears;
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    // The school year we are in (2026 = 2026-2027). In the summer break it is the year that just ended,
    // until the next one starts.
    public SchoolYear current() {
        return schoolYears.findFirstByStartDateLessThanEqualOrderByStartDateDesc(today())
                .orElseThrow(() -> new IllegalStateException("No school year is configured"));
    }

    public int currentSchoolYear() {
        return current().getStartYear();
    }

    public SchoolYear get(int startYear) {
        return schoolYears.findById(startYear)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "School year " + startYear + " not found"));
    }

    // newest first. School years are created and changed only through Flyway migrations, never through the API.
    public List<SchoolYear> findAll() {
        return schoolYears.findAll(Sort.by(Sort.Direction.DESC, "startYear"));
    }

    public Optional<SchoolYear> containing(LocalDate date) {
        return schoolYears.findFirstByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date);
    }
}
