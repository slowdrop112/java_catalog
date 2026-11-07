package ro.catalog.dto;

import java.util.List;

// One semester at one subject: the grades so far and the average (null while the semester is incomplete)
public record SemesterAverages(List<Integer> regularGrades, Integer exam, Integer average) {
}
