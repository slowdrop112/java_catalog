package ro.catalog.dto;

import ro.catalog.model.ClassSubject;

// A class that studies a given subject this school year, and who teaches it there
public record SubjectClassResponse(ClassSummary schoolClass, UserSummary teacher) {

    public static SubjectClassResponse from(ClassSubject classSubject) {
        return new SubjectClassResponse(
                ClassSummary.from(classSubject.getSchoolClass(), classSubject.getSchoolYear()),
                UserSummary.from(classSubject.getTeacher()));
    }
}
