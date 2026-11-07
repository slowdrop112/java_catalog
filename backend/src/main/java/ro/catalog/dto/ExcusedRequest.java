package ro.catalog.dto;

import jakarta.validation.constraints.NotNull;

public record ExcusedRequest(@NotNull Boolean excused) {
}
