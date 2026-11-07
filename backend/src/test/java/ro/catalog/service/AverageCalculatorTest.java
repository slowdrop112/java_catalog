package ro.catalog.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import ro.catalog.model.GradeType;
import ro.catalog.service.AverageCalculator.ScoredGrade;
import ro.catalog.service.AverageCalculator.Status;
import ro.catalog.service.AverageCalculator.SubjectResult;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Unit tests: no database, no Spring, just the rules. They run in milliseconds.
class AverageCalculatorTest {

    // ---- helpers to write grades briefly: regular(1, 8, 6, 7) = three regular grades in semester 1 ----

    private static List<ScoredGrade> regular(int semester, int... scores) {
        return IntStream.of(scores).mapToObj(s -> new ScoredGrade(GradeType.REGULAR, semester, s)).toList();
    }

    private static ScoredGrade exam(int semester, int score) {
        return new ScoredGrade(GradeType.EXAM, semester, score);
    }

    private static ScoredGrade reexam(int score) {
        return new ScoredGrade(GradeType.REEXAM, null, score);
    }

    // a complete semester whose average is exactly `average`: three regular grades and an exam of that value
    private static List<ScoredGrade> semesterWithAverage(int semester, int average) {
        List<ScoredGrade> grades = new ArrayList<>(regular(semester, average, average, average));
        grades.add(exam(semester, average));
        return grades;
    }

    private static List<ScoredGrade> year(List<ScoredGrade> first, List<ScoredGrade> second, ScoredGrade... more) {
        List<ScoredGrade> all = new ArrayList<>(first);
        all.addAll(second);
        all.addAll(List.of(more));
        return all;
    }

    // a finished subject with the given final average
    private static SubjectResult subject(int finalAverage) {
        return new SubjectResult(finalAverage, finalAverage, finalAverage, null, finalAverage);
    }

    private static SubjectResult failedAfterReexam(int annual, int reexam, int finalAverage) {
        return new SubjectResult(annual, annual, annual, reexam, finalAverage);
    }

    private static SubjectResult incompleteSubject() {
        return new SubjectResult(8, null, null, null, null);
    }

    @Nested
    @DisplayName("semester average = round(75% regular + 25% exam)")
    class SemesterAverage {

        @Test
        @DisplayName("regular 8, 6, 7 (average 7) and exam 9 -> 7.5 -> 8")
        void exampleFromTheRules() {
            List<ScoredGrade> grades = new ArrayList<>(regular(1, 8, 6, 7));
            grades.add(exam(1, 9));

            assertThat(AverageCalculator.semesterAverage(grades, 1)).isEqualTo(8);
        }

        @Test
        @DisplayName("exactly .5 rounds up: regular 5, 5, 5 and exam 3 -> 4.5 -> 5")
        void halfRoundsUp() {
            List<ScoredGrade> grades = new ArrayList<>(regular(1, 5, 5, 5));
            grades.add(exam(1, 3));

            assertThat(AverageCalculator.semesterAverage(grades, 1)).isEqualTo(5);
        }

        @Test
        @DisplayName("below .5 rounds down: regular 4, 4, 5 and exam 4 -> 4.25 -> 4")
        void belowHalfRoundsDown() {
            List<ScoredGrade> grades = new ArrayList<>(regular(1, 4, 4, 5));
            grades.add(exam(1, 4));

            assertThat(AverageCalculator.semesterAverage(grades, 1)).isEqualTo(4);
        }

        @Test
        @DisplayName("more than 3 regular grades all count: 10, 10, 10, 2 (average 8) and exam 8 -> 8")
        void allRegularGradesCount() {
            List<ScoredGrade> grades = new ArrayList<>(regular(1, 10, 10, 10, 2));
            grades.add(exam(1, 8));

            assertThat(AverageCalculator.semesterAverage(grades, 1)).isEqualTo(8);
        }

        @Test
        @DisplayName("only 2 regular grades -> incomplete")
        void tooFewRegularGrades() {
            List<ScoredGrade> grades = new ArrayList<>(regular(1, 9, 9));
            grades.add(exam(1, 9));

            assertThat(AverageCalculator.semesterAverage(grades, 1)).isNull();
        }

        @Test
        @DisplayName("no exam -> incomplete")
        void noExam() {
            assertThat(AverageCalculator.semesterAverage(regular(1, 9, 9, 9), 1)).isNull();
        }

        @Test
        @DisplayName("grades of the other semester are not mixed in")
        void semestersAreSeparate() {
            List<ScoredGrade> grades = new ArrayList<>(regular(1, 10, 10, 10));
            grades.add(exam(1, 10));
            grades.addAll(regular(2, 4, 4, 4));
            grades.add(exam(2, 4));

            assertThat(AverageCalculator.semesterAverage(grades, 1)).isEqualTo(10);
            assertThat(AverageCalculator.semesterAverage(grades, 2)).isEqualTo(4);
        }
    }

    @Nested
    @DisplayName("annual average = round((semester 1 + semester 2) / 2)")
    class AnnualAverage {

        @Test
        @DisplayName("4 and 5 -> 4.5 -> 5: passed")
        void fourAndFivePasses() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 4), semesterWithAverage(2, 5)));

            assertThat(result.annualAverage()).isEqualTo(5);
            assertThat(result.finalAverage()).isEqualTo(5);
            assertThat(result.isFailed()).isFalse();
        }

        @Test
        @DisplayName("4 and 4 -> 4: failed, re-exam needed")
        void fourAndFourFails() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 4), semesterWithAverage(2, 4)));

            assertThat(result.finalAverage()).isEqualTo(4);
            assertThat(result.isFailed()).isTrue();
        }

        @Test
        @DisplayName("one incomplete semester -> the subject is incomplete")
        void incompleteSemesterMakesSubjectIncomplete() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 9), regular(2, 9, 9)));

            assertThat(result.semester1()).isEqualTo(9);
            assertThat(result.semester2()).isNull();
            assertThat(result.isComplete()).isFalse();
        }

        @Test
        @DisplayName("no grades at all -> incomplete")
        void noGrades() {
            assertThat(AverageCalculator.subjectResult(List.of()).isComplete()).isFalse();
        }
    }

    @Nested
    @DisplayName("after a re-exam = round((annual + re-exam) / 2)")
    class Reexam {

        @Test
        @DisplayName("annual 4, re-exam 6 -> 5: passed")
        void fourAndSix() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 4), semesterWithAverage(2, 4), reexam(6)));

            assertThat(result.annualAverage()).isEqualTo(4);
            assertThat(result.finalAverage()).isEqualTo(5);
            assertThat(result.isFailed()).isFalse();
        }

        @Test
        @DisplayName("annual 3, re-exam 6 -> 4.5 -> 5: passed")
        void threeAndSix() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 3), semesterWithAverage(2, 3), reexam(6)));

            assertThat(result.finalAverage()).isEqualTo(5);
        }

        @Test
        @DisplayName("annual 2, re-exam 6 -> 4: still failed")
        void twoAndSix() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 2), semesterWithAverage(2, 2), reexam(6)));

            assertThat(result.finalAverage()).isEqualTo(4);
            assertThat(result.isFailed()).isTrue();
            assertThat(result.reexamTaken()).isTrue();
        }

        @Test
        @DisplayName("a re-exam at a passed subject is ignored")
        void reexamIgnoredWhenPassed() {
            SubjectResult result = AverageCalculator.subjectResult(
                    year(semesterWithAverage(1, 8), semesterWithAverage(2, 8), reexam(2)));

            assertThat(result.finalAverage()).isEqualTo(8);
            assertThat(result.reexamTaken()).isFalse();
        }

        @Test
        @DisplayName("two re-exams at one subject are rejected")
        void twoReexams() {
            List<ScoredGrade> grades = year(semesterWithAverage(1, 4), semesterWithAverage(2, 4), reexam(6), reexam(7));

            assertThatThrownBy(() -> AverageCalculator.subjectResult(grades))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("year status and general average")
    class YearStatus {

        @Test
        @DisplayName("all subjects 5 or more -> PROMOTED, general average 7, 8, 9, 10 -> 8.50")
        void promoted() {
            var result = AverageCalculator.yearResult(List.of(subject(7), subject(8), subject(9), subject(10)));

            assertThat(result.status()).isEqualTo(Status.PROMOTED);
            assertThat(result.generalAverage()).isEqualByComparingTo(new BigDecimal("8.50"));
        }

        @Test
        @DisplayName("general average is rounded to 2 decimals: 7, 8, 8 -> 7.67")
        void generalAverageTwoDecimals() {
            var result = AverageCalculator.yearResult(List.of(subject(7), subject(8), subject(8)));

            assertThat(result.generalAverage()).isEqualByComparingTo(new BigDecimal("7.67"));
        }

        @Test
        @DisplayName("exactly 5 passes")
        void fivePasses() {
            assertThat(AverageCalculator.yearResult(List.of(subject(5), subject(5))).status())
                    .isEqualTo(Status.PROMOTED);
        }

        @Test
        @DisplayName("1 failed subject -> REEXAM")
        void oneFailed() {
            assertThat(AverageCalculator.yearResult(List.of(subject(4), subject(9), subject(9))).status())
                    .isEqualTo(Status.REEXAM);
        }

        @Test
        @DisplayName("2 failed subjects -> REEXAM")
        void twoFailed() {
            assertThat(AverageCalculator.yearResult(List.of(subject(4), subject(3), subject(9))).status())
                    .isEqualTo(Status.REEXAM);
        }

        @Test
        @DisplayName("3 failed subjects -> REPEATING")
        void threeFailed() {
            assertThat(AverageCalculator.yearResult(List.of(subject(4), subject(3), subject(2), subject(9))).status())
                    .isEqualTo(Status.REPEATING);
        }

        @Test
        @DisplayName("an incomplete subject -> INCOMPLETE, no general average")
        void incomplete() {
            var result = AverageCalculator.yearResult(List.of(subject(9), incompleteSubject()));

            assertThat(result.status()).isEqualTo(Status.INCOMPLETE);
            assertThat(result.generalAverage()).isNull();
        }

        @Test
        @DisplayName("no subjects at all -> INCOMPLETE, not PROMOTED")
        void noSubjects() {
            var result = AverageCalculator.yearResult(List.of());

            assertThat(result.status()).isEqualTo(Status.INCOMPLETE);
            assertThat(result.generalAverage()).isNull();
        }

        @Test
        @DisplayName("3 failed subjects and an incomplete one -> REPEATING (already certain)")
        void threeFailedAndIncomplete() {
            var result = AverageCalculator.yearResult(
                    List.of(subject(4), subject(3), subject(2), incompleteSubject()));

            assertThat(result.status()).isEqualTo(Status.REPEATING);
        }

        @Test
        @DisplayName("a failed re-exam -> REPEATING")
        void failedReexam() {
            var result = AverageCalculator.yearResult(List.of(failedAfterReexam(2, 6, 4), subject(9)));

            assertThat(result.status()).isEqualTo(Status.REPEATING);
        }

        @Test
        @DisplayName("all re-exams passed -> PROMOTED")
        void passedReexams() {
            var result = AverageCalculator.yearResult(
                    List.of(new SubjectResult(4, 4, 4, 6, 5), subject(9)));

            assertThat(result.status()).isEqualTo(Status.PROMOTED);
            assertThat(result.generalAverage()).isEqualByComparingTo(new BigDecimal("7.00"));
        }
    }
}
