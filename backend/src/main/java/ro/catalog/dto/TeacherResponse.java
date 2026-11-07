package ro.catalog.dto;

import ro.catalog.model.Teacher;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

// homeroomClass is the class this teacher leads this school year, or null
public record TeacherResponse(
        Integer id,
        String firstName,
        String lastName,
        String email,
        LocalDate birthDate,
        boolean active,
        List<SubjectResponse> subjects,
        ClassSummary homeroomClass) {

    public static TeacherResponse from(Teacher teacher, ClassSummary homeroomClass) {
        List<SubjectResponse> subjects = teacher.getSubjects().stream()
                .map(SubjectResponse::from)
                .sorted(Comparator.comparing(SubjectResponse::name))
                .toList();
        return new TeacherResponse(teacher.getId(), teacher.getFirstName(), teacher.getLastName(),
                teacher.getEmail(), teacher.getBirthDate(), teacher.isActive(), subjects, homeroomClass);
    }
}
