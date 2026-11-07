package ro.catalog.dto;

import ro.catalog.model.Grade;
import ro.catalog.model.GradeType;
import ro.catalog.model.Subject;
import ro.catalog.service.AverageCalculator.SubjectResult;

import java.util.List;

// A student's situation at one subject in one school year
public record SubjectAverages(
        SubjectResponse subject,
        SemesterAverages semester1,
        SemesterAverages semester2,
        Integer annualAverage,
        Integer reexamScore,
        Integer finalAverage,   // null while incomplete
        boolean complete,
        boolean failed) {

    // grades: the student's grades at this subject in the school year, oldest first
    public static SubjectAverages from(Subject subject, List<Grade> grades, SubjectResult result) {
        return new SubjectAverages(SubjectResponse.from(subject),
                semester(grades, 1, result.semester1()), semester(grades, 2, result.semester2()),
                result.annualAverage(), result.reexamScore(), result.finalAverage(),
                result.isComplete(), result.isFailed());
    }

    private static SemesterAverages semester(List<Grade> grades, int semester, Integer average) {
        List<Integer> regular = grades.stream()
                .filter(g -> g.getGradeType() == GradeType.REGULAR && Integer.valueOf(semester).equals(g.getSemester()))
                .map(Grade::getScore)
                .toList();
        Integer exam = grades.stream()
                .filter(g -> g.getGradeType() == GradeType.EXAM && Integer.valueOf(semester).equals(g.getSemester()))
                .map(Grade::getScore)
                .findFirst()
                .orElse(null);
        return new SemesterAverages(regular, exam, average);
    }
}
