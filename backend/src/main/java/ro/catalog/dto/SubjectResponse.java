package ro.catalog.dto;

import ro.catalog.model.Subject;

public record SubjectResponse(Integer id, String name, boolean active) {

    public static SubjectResponse from(Subject subject) {
        return new SubjectResponse(subject.getId(), subject.getName(), subject.isActive());
    }
}
