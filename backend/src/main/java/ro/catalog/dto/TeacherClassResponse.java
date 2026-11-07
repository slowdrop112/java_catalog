package ro.catalog.dto;

import ro.catalog.model.ClassSubject;

// One line of a teacher's workload this school year: which class, which subject
public record TeacherClassResponse(ClassSummary schoolClass, SubjectResponse subject) {

    public static TeacherClassResponse from(ClassSubject classSubject) {
        return new TeacherClassResponse(
                ClassSummary.from(classSubject.getSchoolClass(), classSubject.getSchoolYear()),
                SubjectResponse.from(classSubject.getSubject()));
    }
}
