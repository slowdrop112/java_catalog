package ro.catalog.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import ro.catalog.model.StartReason;

import java.time.LocalDate;

// What a client sends to add a student. Every new student is enrolled in a class right away.
public record CreateStudentRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 5) String fatherInitial,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Past LocalDate birthDate,
        @NotBlank @Size(max = 20) String registrationNumber,
        @NotNull Integer classId,
        @NotNull StartReason startReason, // ADMITTED (9th grade) or TRANSFERRED_IN (from another school)
        LocalDate startDate) {            // optional, defaults to today
}
