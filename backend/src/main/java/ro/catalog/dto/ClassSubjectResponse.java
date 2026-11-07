package ro.catalog.dto;

import ro.catalog.model.ClassSubject;

// One line of a class's curriculum: the subject and who teaches it this school year
public record ClassSubjectResponse(SubjectResponse subject, UserSummary teacher) {

    public static ClassSubjectResponse from(ClassSubject classSubject) {
        return new ClassSubjectResponse(SubjectResponse.from(classSubject.getSubject()),
                UserSummary.from(classSubject.getTeacher()));
    }
}
