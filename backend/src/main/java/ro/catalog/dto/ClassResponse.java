package ro.catalog.dto;

import ro.catalog.model.SchoolClass;

// name is computed for the school year ("10A"); studentCount = students currently enrolled
public record ClassResponse(
        Integer id,
        String name,
        String section,
        String specialization,
        Integer startYear,
        Integer endYear,
        UserSummary homeroomTeacher,
        long studentCount) {

    public static ClassResponse from(SchoolClass schoolClass, int schoolYear, long studentCount) {
        return new ClassResponse(schoolClass.getId(), schoolClass.nameIn(schoolYear), schoolClass.getSection(),
                schoolClass.getSpecialization(), schoolClass.getStartYear(), schoolClass.getEndYear(),
                UserSummary.from(schoolClass.getHomeroomTeacher()), studentCount);
    }
}
