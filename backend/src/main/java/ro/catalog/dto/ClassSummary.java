package ro.catalog.dto;

import ro.catalog.model.SchoolClass;

// A short reference to a class inside another response
public record ClassSummary(Integer id, String name) {

    public static ClassSummary from(SchoolClass schoolClass, int schoolYear) {
        return new ClassSummary(schoolClass.getId(), schoolClass.nameIn(schoolYear));
    }
}
