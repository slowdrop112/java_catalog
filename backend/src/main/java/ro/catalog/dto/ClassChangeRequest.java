package ro.catalog.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

// Move a student to another class of the same cohort (same grade level), e.g. 10B -> 10A
public record ClassChangeRequest(
        @NotNull Integer classId,
        LocalDate date) { // optional, defaults to today
}
