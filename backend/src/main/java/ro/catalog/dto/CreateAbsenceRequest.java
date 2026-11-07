package ro.catalog.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateAbsenceRequest(
        @NotNull Integer studentId,
        @NotNull Integer subjectId,
        @NotNull Integer teacherId,
        LocalDate absentOn) { // optional, defaults to today
}
