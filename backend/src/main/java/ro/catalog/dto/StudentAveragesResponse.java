package ro.catalog.dto;

import ro.catalog.service.AverageCalculator.Status;

import java.math.BigDecimal;
import java.util.List;

// A student's whole school year: every subject of their class, the year status and the general average
public record StudentAveragesResponse(
        UserSummary student,
        ClassSummary schoolClass,
        Integer schoolYear,
        List<SubjectAverages> subjects,
        Status status,
        BigDecimal generalAverage) { // 2 decimals; null unless every subject is complete
}
