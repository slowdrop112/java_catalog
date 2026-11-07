package ro.catalog.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

// The full list of subjects a teacher can teach (replaces the previous list; at least one)
public record SubjectIdsRequest(@NotEmpty Set<@NotNull Integer> subjectIds) {
}
