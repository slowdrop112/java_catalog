package ro.catalog.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

// startYear 2026 = school year 2026-2027
@Entity
@Table(name = "school_years")
public class SchoolYear {

    @Id
    private Integer startYear;

    private LocalDate startDate;
    private LocalDate firstSemesterEnd;
    private LocalDate secondSemesterStart;
    private LocalDate closingDate;  // annual averages and outcomes are computed on this day
    private LocalDate endDate;      // re-exams are possible until this day; then the year is finalized
    private LocalDateTime closedAt;
    private LocalDateTime finalizedAt;

    protected SchoolYear() {
        // required by JPA
    }

    public SchoolYear(Integer startYear, LocalDate startDate, LocalDate firstSemesterEnd,
                      LocalDate secondSemesterStart, LocalDate closingDate, LocalDate endDate) {
        this.startYear = startYear;
        this.startDate = startDate;
        this.firstSemesterEnd = firstSemesterEnd;
        this.secondSemesterStart = secondSemesterStart;
        this.closingDate = closingDate;
        this.endDate = endDate;
    }

    // a school day on which regular grades and absences can be recorded: inside a semester, before the closing date
    public boolean isInSession(LocalDate date) {
        boolean firstSemester = !date.isBefore(startDate) && !date.isAfter(firstSemesterEnd);
        boolean secondSemester = !date.isBefore(secondSemesterStart) && date.isBefore(closingDate);
        return firstSemester || secondSemester;
    }

    // between the closing date and the end of the school year: the time for re-exams
    public boolean isReexamPeriod(LocalDate date) {
        return !date.isBefore(closingDate) && !date.isAfter(endDate);
    }

    public int semesterOf(LocalDate date) {
        return date.isAfter(firstSemesterEnd) ? 2 : 1;
    }

    public boolean isClosed() {
        return closedAt != null;
    }

    public boolean isFinalized() {
        return finalizedAt != null;
    }

    public Integer getStartYear() {
        return startYear;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getFirstSemesterEnd() {
        return firstSemesterEnd;
    }

    public LocalDate getSecondSemesterStart() {
        return secondSemesterStart;
    }

    public LocalDate getClosingDate() {
        return closingDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public LocalDateTime getFinalizedAt() {
        return finalizedAt;
    }

    public void setFinalizedAt(LocalDateTime finalizedAt) {
        this.finalizedAt = finalizedAt;
    }
}
