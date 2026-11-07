package ro.catalog.dto;

import ro.catalog.model.EndReason;
import ro.catalog.model.Enrollment;
import ro.catalog.model.StartReason;

import java.time.LocalDate;

// One period of a student's history. The class is named as it was when the period started ("9B").
public record EnrollmentResponse(
        Integer id,
        ClassSummary schoolClass,
        LocalDate startDate,
        StartReason startReason,
        LocalDate endDate,
        EndReason endReason) {

    public static EnrollmentResponse from(Enrollment enrollment) {
        LocalDate start = enrollment.getStartDate();
        // ponytail: school year by calendar (September-August), not looked up in school_years; same result
        // except for the few days in early September before classes start
        int schoolYear = start.getMonthValue() >= 9 ? start.getYear() : start.getYear() - 1;
        return new EnrollmentResponse(enrollment.getId(), ClassSummary.from(enrollment.getSchoolClass(), schoolYear),
                start, enrollment.getStartReason(), enrollment.getEndDate(), enrollment.getEndReason());
    }
}
