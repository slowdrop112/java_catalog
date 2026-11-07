package ro.catalog.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.catalog.model.EndReason;
import ro.catalog.model.Enrollment;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.SchoolYear;
import ro.catalog.model.StartReason;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.SchoolYearRepository;
import ro.catalog.service.AverageCalculator.Status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// The two automatic steps at the end of a school year (run by SchoolYearJob):
//   close    - on the closing date: regular grades stop, re-exams and completing incomplete semesters start
//   finalize - after the end date: promoted 12th graders graduate; everyone who did not pass repeats the year
//              in the class with the same letter of the next cohort
@Service
public class SchoolYearClosingService {

    private final SchoolYearRepository schoolYears;
    private final EnrollmentRepository enrollments;
    private final SchoolClassRepository classes;
    private final AverageService averageService;
    private final Clock clock;

    public SchoolYearClosingService(SchoolYearRepository schoolYears, EnrollmentRepository enrollments,
                                    SchoolClassRepository classes, AverageService averageService, Clock clock) {
        this.schoolYears = schoolYears;
        this.enrollments = enrollments;
        this.classes = classes;
        this.averageService = averageService;
        this.clock = clock;
    }

    // Averages are computed from the grades at any time, so closing only changes which grades are accepted.
    // The year is loaded here, inside the transaction, so the change is saved at commit.
    @Transactional
    public void close(int schoolYear) {
        load(schoolYear).setClosedAt(LocalDateTime.now(clock));
    }

    // All or nothing: if one repeater has no class to move to, nothing changes and the job retries the next day
    @Transactional
    public void finalizeYear(int schoolYear) {
        SchoolYear year = load(schoolYear);
        // the old period covers the whole school year (up to and including the end date); the next one starts after it
        LocalDate nextStart = year.getEndDate().plusDays(1);

        List<Enrollment> graduates = new ArrayList<>();
        List<Enrollment> repeaters = new ArrayList<>();
        List<SchoolClass> repeatIn = new ArrayList<>();

        // first decide for everyone, then change anything
        for (Enrollment enrollment : enrollments.findByEndDateIsNull()) {
            SchoolClass schoolClass = enrollment.getSchoolClass();
            if (!schoolClass.isActiveIn(schoolYear) || enrollment.getStartDate().isAfter(year.getEndDate())) {
                continue; // e.g. a class created in advance for the next cohort, or a student who joined later
            }
            AverageService.Situation situation = averageService.situation(enrollment.getStudent(), year);
            if (situation == null) {
                continue;
            }
            Status status = situation.yearResult().status();
            boolean lastYearOfStudy = schoolClass.getEndYear() == schoolYear + 1;

            if (status == Status.PROMOTED) {
                if (lastYearOfStudy) {
                    graduates.add(enrollment);
                }
                // promoted in 9th-11th grade: nothing to do, the class moves up a year by itself
            } else {
                // REPEATING, an unresolved REEXAM, or still INCOMPLETE at the end of the year
                SchoolClass target = classes.findBySectionAndStartYear(schoolClass.getSection(),
                                schoolClass.getStartYear() + 1)
                        .orElseThrow(() -> new IllegalStateException("Cannot finalize " + schoolYear + ": "
                                + enrollment.getStudent().getFullName() + " repeats the year, but class "
                                + schoolClass.getSection() + " of cohort " + (schoolClass.getStartYear() + 1)
                                + " does not exist yet"));
                repeaters.add(enrollment);
                repeatIn.add(target);
            }
        }

        graduates.forEach(e -> e.close(nextStart, EndReason.GRADUATED));
        repeaters.forEach(e -> e.close(nextStart, EndReason.REPEATING));
        // send the closing UPDATEs before the new periods are INSERTed (one open enrollment per student)
        enrollments.flush();
        for (int i = 0; i < repeaters.size(); i++) {
            enrollments.save(new Enrollment(repeaters.get(i).getStudent(), repeatIn.get(i), nextStart,
                    StartReason.REPEATING));
        }
        year.setFinalizedAt(LocalDateTime.now(clock));
    }

    private SchoolYear load(int schoolYear) {
        return schoolYears.findById(schoolYear)
                .orElseThrow(() -> new IllegalArgumentException("School year " + schoolYear + " does not exist"));
    }
}
