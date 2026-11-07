package ro.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Rename a subject, or deactivate it (active = false) when it is no longer taught
public record UpdateSubjectRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull Boolean active) {
}
