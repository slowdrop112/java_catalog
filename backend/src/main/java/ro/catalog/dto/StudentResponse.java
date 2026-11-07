package ro.catalog.dto;

import ro.catalog.model.Enrollment;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.Student;

import java.time.LocalDate;

// What the API sends back for a student. currentClass is null if the student is no longer enrolled
// (graduated, transferred out, withdrawn).
public record StudentResponse(
        Integer id,
        String firstName,
        String lastName,
        String fatherInitial,
        String email,
        LocalDate birthDate,
        String registrationNumber,
        CurrentClass currentClass) {

    public record CurrentClass(Integer id, String name, String specialization) {
    }

    public static StudentResponse from(Student student, Enrollment openEnrollment, int schoolYear) {
        CurrentClass currentClass = null;
        if (openEnrollment != null) {
            SchoolClass schoolClass = openEnrollment.getSchoolClass();
            currentClass = new CurrentClass(schoolClass.getId(), schoolClass.nameIn(schoolYear),
                    schoolClass.getSpecialization());
        }
        return new StudentResponse(student.getId(), student.getFirstName(), student.getLastName(),
                student.getFatherInitial(), student.getEmail(), student.getBirthDate(),
                student.getRegistrationNumber(), currentClass);
    }
}
