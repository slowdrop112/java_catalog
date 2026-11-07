package ro.catalog.dto;

import jakarta.validation.constraints.NotNull;
import ro.catalog.model.EndReason;

import java.time.LocalDate;

// A student leaving the school: TRANSFERRED_OUT (to another school) or WITHDRAWN. Their history stays.
public record DepartureRequest(
        @NotNull EndReason reason,
        LocalDate date) { // optional, defaults to today
}
