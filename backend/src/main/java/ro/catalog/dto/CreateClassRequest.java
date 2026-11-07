package ro.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// A new cohort's class, e.g. section "C", starting in 9th grade in startYear
public record CreateClassRequest(
        @NotBlank @Pattern(regexp = "[A-Z]", message = "must be one capital letter") String section,
        @NotBlank @Size(max = 100) String specialization,
        @NotNull Integer startYear,
        @NotNull Integer homeroomTeacherId) {
}
