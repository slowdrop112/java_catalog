package ro.catalog.dto;

import ro.catalog.model.Absence;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AbsenceResponse(
        Integer id,
        SubjectResponse subject,
        UserSummary teacher,
        LocalDate absentOn,
        boolean excused,
        LocalDateTime createdAt) {

    public static AbsenceResponse from(Absence absence) {
        return new AbsenceResponse(absence.getId(), SubjectResponse.from(absence.getSubject()),
                UserSummary.from(absence.getTeacher()), absence.getAbsentOn(), absence.isExcused(),
                absence.getCreatedAt());
    }
}
