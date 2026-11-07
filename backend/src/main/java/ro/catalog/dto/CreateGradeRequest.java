package ro.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import ro.catalog.model.GradeType;

import java.time.LocalDate;

// teacherId is sent explicitly for now; once there is a login it will be the logged-in teacher
public record CreateGradeRequest(
        @NotNull Integer studentId,
        @NotNull Integer subjectId,
        @NotNull Integer teacherId,
        @NotNull @Min(1) @Max(10) Integer score,
        @NotNull GradeType type,
        @Min(1) @Max(2) Integer semester, // required for REGULAR and EXAM (the date must fall in it); none for REEXAM
        LocalDate givenOn) {              // optional, defaults to today
}
