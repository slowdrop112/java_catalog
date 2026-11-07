package ro.catalog.service;

import ro.catalog.model.GradeType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;

// The catalog's averaging rules, as pure functions (no database, no Spring), so they can be tested in isolation.
//
// Per subject and semester: at least 3 regular grades and exactly 1 exam, otherwise the semester is incomplete.
//   semester average = round(75% * average of regular grades + 25% * exam)
//   annual average   = round((semester 1 + semester 2) / 2)
//   after a re-exam  = round((annual average + re-exam) / 2)          (only for a failed subject)
// A subject passes with 5 or more. Rounding is always half up (4.5 -> 5).
// General average = mean of the subjects' final averages, rounded to 2 decimals (used for ranking only).
//
// All divisions are done once, at the end, with BigDecimal: with double, a value that should be exactly 4.5 can
// come out as 4.4999999 and be rounded down, failing a student who passed.
public final class AverageCalculator {

    public static final int PASSING_AVERAGE = 5;
    static final int MIN_REGULAR_GRADES = 3;
    private static final int MAX_FAILED_SUBJECTS_FOR_REEXAM = 2;

    // the part of a grade the rules care about
    public record ScoredGrade(GradeType type, Integer semester, int score) {
    }

    // finalAverage is null while the subject is incomplete
    public record SubjectResult(Integer semester1, Integer semester2, Integer annualAverage, Integer reexamScore,
                                Integer finalAverage) {

        public boolean isComplete() {
            return finalAverage != null;
        }

        public boolean isFailed() {
            return isComplete() && finalAverage < PASSING_AVERAGE;
        }

        public boolean reexamTaken() {
            return reexamScore != null;
        }
    }

    public enum Status {
        PROMOTED,   // every subject passed
        REEXAM,     // 1-2 subjects failed, re-exams still possible ("corigent")
        REPEATING,  // 3+ subjects failed, or a re-exam failed
        INCOMPLETE  // a subject is missing grades or the exam ("situatie neincheiata")
    }

    // generalAverage is null unless every subject is complete
    public record YearResult(Status status, BigDecimal generalAverage) {
    }

    private AverageCalculator() {
    }

    // The result of one subject for one student, from all their grades at it in one school year
    public static SubjectResult subjectResult(Collection<ScoredGrade> grades) {
        Integer semester1 = semesterAverage(grades, 1);
        Integer semester2 = semesterAverage(grades, 2);
        Integer annual = semester1 != null && semester2 != null ? roundedHalf(semester1 + semester2) : null;

        List<Integer> reexams = grades.stream()
                .filter(g -> g.type() == GradeType.REEXAM)
                .map(ScoredGrade::score)
                .toList();
        if (reexams.size() > 1) {
            throw new IllegalArgumentException("A subject has at most one re-exam, found " + reexams.size());
        }
        Integer reexam = reexams.isEmpty() ? null : reexams.getFirst();

        Integer finalAverage = annual;
        // a re-exam only counts for a subject that was failed
        if (annual != null && annual < PASSING_AVERAGE && reexam != null) {
            finalAverage = roundedHalf(annual + reexam);
        } else {
            reexam = null;
        }
        return new SubjectResult(semester1, semester2, annual, reexam, finalAverage);
    }

    // null when the semester is incomplete: fewer than 3 regular grades, or not exactly one exam
    static Integer semesterAverage(Collection<ScoredGrade> grades, int semester) {
        List<Integer> regular = scores(grades, GradeType.REGULAR, semester);
        List<Integer> exams = scores(grades, GradeType.EXAM, semester);
        if (regular.size() < MIN_REGULAR_GRADES || exams.size() != 1) {
            return null;
        }
        // 0.75 * (sum / n) + 0.25 * exam  ==  (3 * sum + exam * n) / (4 * n), so only one division is needed
        int sum = regular.stream().mapToInt(Integer::intValue).sum();
        int n = regular.size();
        return round(3 * sum + exams.getFirst() * n, 4 * n);
    }

    // The year's status and general average for one student, from their result at every subject they study
    public static YearResult yearResult(Collection<SubjectResult> subjects) {
        long failed = subjects.stream().filter(SubjectResult::isFailed).count();
        // no subjects at all (e.g. an empty curriculum) cannot count as passing everything
        boolean incomplete = subjects.isEmpty() || subjects.stream().anyMatch(s -> !s.isComplete());
        boolean failedReexam = subjects.stream().anyMatch(s -> s.isFailed() && s.reexamTaken());

        Status status;
        if (failed > MAX_FAILED_SUBJECTS_FOR_REEXAM) {
            status = Status.REPEATING;   // already certain, whatever the incomplete subjects turn out to be
        } else if (incomplete) {
            status = Status.INCOMPLETE;  // re-exams only once the situation is complete
        } else if (failedReexam) {
            status = Status.REPEATING;
        } else if (failed > 0) {
            status = Status.REEXAM;
        } else {
            status = Status.PROMOTED;
        }

        BigDecimal generalAverage = null;
        if (!incomplete) {
            int sum = subjects.stream().mapToInt(SubjectResult::finalAverage).sum();
            generalAverage = BigDecimal.valueOf(sum)
                    .divide(BigDecimal.valueOf(subjects.size()), 2, RoundingMode.HALF_UP);
        }
        return new YearResult(status, generalAverage);
    }

    private static List<Integer> scores(Collection<ScoredGrade> grades, GradeType type, int semester) {
        return grades.stream()
                .filter(g -> g.type() == type && g.semester() != null && g.semester() == semester)
                .map(ScoredGrade::score)
                .toList();
    }

    // round(value / 2), half up
    private static int roundedHalf(int value) {
        return round(value, 2);
    }

    // round(numerator / denominator) to a whole number, half up, with no intermediate rounding
    private static int round(int numerator, int denominator) {
        return BigDecimal.valueOf(numerator)
                .divide(BigDecimal.valueOf(denominator), 0, RoundingMode.HALF_UP)
                .intValueExact();
    }
}
