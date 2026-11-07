package ro.catalog.dto;

import jakarta.validation.constraints.NotNull;

// Body for operations that just pick a teacher: a class's homeroom teacher, or who teaches a subject to a class
public record TeacherIdRequest(@NotNull Integer teacherId) {
}
