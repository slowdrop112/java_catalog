package ro.catalog.dto;

import ro.catalog.model.Grade;
import ro.catalog.model.GradeType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record GradeResponse(
        Integer id,
        SubjectResponse subject,
        UserSummary teacher,
        Integer score,
        GradeType type,
        Integer semester,          // 1 or 2; null for re-exams
        LocalDate givenOn,      // when the grade was earned
        LocalDateTime createdAt) { // when it was entered

    public static GradeResponse from(Grade grade) {
        return new GradeResponse(grade.getId(), SubjectResponse.from(grade.getSubject()),
                UserSummary.from(grade.getTeacher()), grade.getScore(), grade.getGradeType(), grade.getSemester(), grade.getGivenOn(),
                grade.getCreatedAt());
    }
}
