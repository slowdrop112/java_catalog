package ro.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Correcting a mistyped score; the student, subject, teacher, type and date of a grade never change
public record UpdateGradeRequest(@NotNull @Min(1) @Max(10) Integer score) {
}
