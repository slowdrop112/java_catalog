package ro.catalog.dto;

import ro.catalog.model.SchoolYear;

import java.time.LocalDate;

public record SchoolYearResponse(
        Integer startYear,
        String name,                    // "2026-2027"
        LocalDate startDate,
        LocalDate firstSemesterEnd,
        LocalDate secondSemesterStart,
        LocalDate secondSemesterEnd,    // the day before the closing date
        LocalDate closingDate,
        LocalDate endDate,
        boolean closed,
        boolean finalized) {

    public static SchoolYearResponse from(SchoolYear year) {
        return new SchoolYearResponse(year.getStartYear(), year.getStartYear() + "-" + (year.getStartYear() + 1),
                year.getStartDate(), year.getFirstSemesterEnd(), year.getSecondSemesterStart(),
                year.getClosingDate().minusDays(1), year.getClosingDate(), year.getEndDate(),
                year.isClosed(), year.isFinalized());
    }
}
