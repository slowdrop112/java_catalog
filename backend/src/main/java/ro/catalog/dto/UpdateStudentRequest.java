package ro.catalog.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// Personal data only. The registration number never changes; the class changes through enrollments.
public record UpdateStudentRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 5) String fatherInitial,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Past LocalDate birthDate) {
}
