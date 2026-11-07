package ro.catalog;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import ro.catalog.model.ClassSubject;
import ro.catalog.model.EndReason;
import ro.catalog.model.Enrollment;
import ro.catalog.model.Grade;
import ro.catalog.model.GradeType;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.StartReason;
import ro.catalog.model.Student;
import ro.catalog.repository.ClassSubjectRepository;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.GradeRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.SchoolYearRepository;
import ro.catalog.repository.StudentRepository;
import ro.catalog.repository.SubjectRepository;
import ro.catalog.repository.TeacherRepository;
import ro.catalog.service.SchoolYearJob;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// The end of school year 2026-2027, with the clock moved: closing on 15 June, re-exams and completions in the
// summer, finalizing on 1 September. The setup uses repositories to write a whole year of grades at once;
// the behaviour under test goes through the HTTP API and the nightly job, as in production.
class SchoolYearFlowTest extends IntegrationTest {

    private static final int SCHOOL_YEAR = 2026;
    private static final LocalDate CLOSING_DAY = LocalDate.of(2027, 6, 15);
    private static final LocalDate SUMMER_DAY = LocalDate.of(2027, 7, 1);
    private static final LocalDate FINALIZING_DAY = LocalDate.of(2027, 9, 1);

    private static final int CLASS_9A = 3;
    private static final int MATEMATICA = 1;
    private static final int INFORMATICA = 2;
    private static final int FIZICA = 3;
    private static final int POPESCU = 1;
    private static final int IONESCU = 2;
    private static final int STAN = 4;
    private static final int MARIN = 6;
    private static final int ROBERT_PAVEL = 22;
    private static final int ALEXANDRU_POPA = 7;

    @Autowired private SchoolYearJob job;
    @Autowired private SchoolYearRepository schoolYears;
    @Autowired private StudentRepository students;
    @Autowired private EnrollmentRepository enrollments;
    @Autowired private SchoolClassRepository classes;
    @Autowired private ClassSubjectRepository classSubjects;
    @Autowired private GradeRepository grades;
    @Autowired private SubjectRepository subjects;
    @Autowired private TeacherRepository teachers;

    // ---------- setup helpers ----------

    private Student newStudent(String name, SchoolClass schoolClass, LocalDate since) {
        Student student = students.save(new Student("Test", name, name.toLowerCase() + "@flow.test",
                LocalDate.of(2011, 1, 1), "T.", "FLOW-" + name));
        enrollments.save(new Enrollment(student, schoolClass, since, StartReason.ADMITTED));
        return student;
    }

    // A whole year at every subject of the class: per semester 3 regular grades and an exam, all with the same
    // score (default, or the one given for a subject), so every semester average equals that score.
    // Subjects listed in noSecondExam miss their semester 2 exam, which leaves them incomplete.
    private void gradesForTheYear(Student student, SchoolClass schoolClass, int score, Map<Integer, Integer> scoreFor,
                                  Set<Integer> noSecondExam) {
        for (ClassSubject cs : classSubjects.findBySchoolClassIdAndSchoolYearOrderBySubjectName(
                schoolClass.getId(), SCHOOL_YEAR)) {
            int subjectScore = scoreFor.getOrDefault(cs.getSubject().getId(), score);
            for (int semester = 1; semester <= 2; semester++) {
                LocalDate start = semester == 1 ? LocalDate.of(2026, 11, 10) : LocalDate.of(2027, 3, 1);
                for (int i = 0; i < 3; i++) {
                    grades.save(new Grade(student, cs.getSubject(), cs.getTeacher(), subjectScore, GradeType.REGULAR,
                            semester, start.plusDays(i)));
                }
                if (semester == 1 || !noSecondExam.contains(cs.getSubject().getId())) {
                    grades.save(new Grade(student, cs.getSubject(), cs.getTeacher(), subjectScore, GradeType.EXAM,
                            semester, start.plusDays(10)));
                }
            }
        }
    }

    private SchoolClass nineA() {
        return classes.findById(CLASS_9A).orElseThrow();
    }

    private void runJobOn(LocalDate day) {
        clock.setDate(day);
        job.run();
    }

    private MvcTestResult postGrade(Student student, int subjectId, int teacherId, int score, String type,
                                    Integer semester, LocalDate date) {
        String body = """
                { "studentId": %d, "subjectId": %d, "teacherId": %d, "score": %d, "type": "%s",
                  "semester": %s, "givenOn": "%s" }
                """.formatted(student.getId(), subjectId, teacherId, score, type, semester, date);
        return mvc.post().uri("/api/grades").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private MvcTestResult averages(Student student) {
        return mvc.get().uri("/api/students/{id}/averages", student.getId()).exchange();
    }

    private Enrollment openEnrollment(int studentId) {
        return enrollments.findByStudentIdAndEndDateIsNull(studentId).orElse(null);
    }

    // ---------- tests ----------

    @Test
    @DisplayName("a failed subject: re-exam only after closing, only at that subject, only once -> promoted")
    void reexam() {
        Student student = newStudent("Reexam", nineA(), TODAY);
        gradesForTheYear(student, nineA(), 8, Map.of(MATEMATICA, 4), Set.of());

        // Matematică 4 -> already REEXAM, but the year is still open
        assertThat(averages(student)).hasStatusOk().bodyJson().extractingPath("$.status").isEqualTo("REEXAM");
        assertThat(postGrade(student, MATEMATICA, IONESCU, 6, "REEXAM", null, TODAY))
                .hasStatus(HttpStatus.BAD_REQUEST);

        runJobOn(CLOSING_DAY);
        assertThat(schoolYears.findById(SCHOOL_YEAR).orElseThrow().isClosed()).isTrue();

        clock.setDate(SUMMER_DAY);
        // Informatică was passed: no re-exam there
        assertThat(postGrade(student, INFORMATICA, IONESCU, 9, "REEXAM", null, SUMMER_DAY))
                .hasStatus(HttpStatus.BAD_REQUEST);
        // after closing, regular grades only complete an incomplete semester; this one already has 3
        assertThat(postGrade(student, MATEMATICA, IONESCU, 9, "REGULAR", 2, SUMMER_DAY))
                .hasStatus(HttpStatus.CONFLICT);
        // the re-exam: (4 + 6) / 2 = 5 -> passed
        assertThat(postGrade(student, MATEMATICA, IONESCU, 6, "REEXAM", null, SUMMER_DAY))
                .hasStatus(HttpStatus.CREATED);
        assertThat(postGrade(student, MATEMATICA, IONESCU, 9, "REEXAM", null, SUMMER_DAY))
                .hasStatus(HttpStatus.CONFLICT);

        assertThat(averages(student)).bodyJson().extractingPath("$.status").isEqualTo("PROMOTED");
        assertThat(averages(student)).bodyJson()
                .extractingPath("$.subjects[?(@.subject.id == 1)].finalAverage").asArray().containsExactly(5);
    }

    @Test
    @DisplayName("a missing exam: incomplete, completed after closing with the exam of that semester -> promoted")
    void completingAnIncompleteSituation() {
        Student student = newStudent("Incomplete", nineA(), TODAY);
        gradesForTheYear(student, nineA(), 8, Map.of(), Set.of(FIZICA));
        assertThat(averages(student)).bodyJson().extractingPath("$.status").isEqualTo("INCOMPLETE");

        runJobOn(CLOSING_DAY);
        clock.setDate(SUMMER_DAY);

        // no re-exam while incomplete
        assertThat(postGrade(student, FIZICA, POPESCU, 8, "REEXAM", null, SUMMER_DAY)).hasStatus(HttpStatus.CONFLICT);
        // the missing exam of semester 2 at Fizică (taught in 9A by Popescu)
        assertThat(postGrade(student, FIZICA, POPESCU, 8, "EXAM", 2, SUMMER_DAY)).hasStatus(HttpStatus.CREATED);

        assertThat(averages(student)).bodyJson().extractingPath("$.status").isEqualTo("PROMOTED");
    }

    @Test
    @DisplayName("finalizing: waits for the repeaters' classes, then 12th graders graduate and the rest repeat")
    void finalizing() {
        // a 12th grade class (cohort 2023-2027) with one student who passes, and a 9A student who passes
        SchoolClass twelfthGrade = classes.save(new SchoolClass("G", "Test", 2023, 2027,
                teachers.findById(MARIN).orElseThrow()));
        classSubjects.save(new ClassSubject(twelfthGrade, subjects.findById(MATEMATICA).orElseThrow(), SCHOOL_YEAR,
                teachers.findById(POPESCU).orElseThrow()));
        Student graduate = newStudent("Graduate", twelfthGrade, LocalDate.of(2023, 9, 11));
        gradesForTheYear(graduate, twelfthGrade, 9, Map.of(), Set.of());
        Student promoted = newStudent("Promoted", nineA(), TODAY);
        gradesForTheYear(promoted, nineA(), 8, Map.of(), Set.of());

        runJobOn(CLOSING_DAY);
        runJobOn(FINALIZING_DAY);

        // the demo students' 2026-2027 is incomplete, so they repeat; the 2026 cohort's repeaters need the
        // 2027 cohort's classes, which do not exist yet -> nothing changes
        assertThat(schoolYears.findById(SCHOOL_YEAR).orElseThrow().isFinalized()).isFalse();
        assertThat(openEnrollment(graduate.getId())).isNotNull();

        // the school creates next year's 9A and 9B; the next night the job succeeds
        SchoolClass nextNineA = classes.save(new SchoolClass("A", "Matematică-Informatică", 2027, 2031,
                teachers.findById(STAN).orElseThrow()));
        classes.save(new SchoolClass("B", "Filologie", 2027, 2031, teachers.findById(MARIN).orElseThrow()));
        runJobOn(FINALIZING_DAY.plusDays(1));
        assertThat(schoolYears.findById(SCHOOL_YEAR).orElseThrow().isFinalized()).isTrue();

        // passed 12th grade -> graduated, no class any more
        assertThat(openEnrollment(graduate.getId())).isNull();
        List<Enrollment> history = enrollments.findByStudentIdOrderByStartDate(graduate.getId());
        assertThat(history.getLast().getEndReason()).isEqualTo(EndReason.GRADUATED);

        // passed 9th grade -> stays in the same class, which becomes 10A
        assertThat(openEnrollment(promoted.getId()).getSchoolClass().getId()).isEqualTo(CLASS_9A);

        // Robert Pavel (9A, 2026 cohort) repeats in the 2027 cohort's 9A
        Enrollment robert = openEnrollment(ROBERT_PAVEL);
        assertThat(robert.getSchoolClass().getId()).isEqualTo(nextNineA.getId());
        assertThat(robert.getStartReason()).isEqualTo(StartReason.REPEATING);

        // Alexandru Popa (10A, 2025 cohort) repeats in the class with the same letter of the 2026 cohort
        assertThat(openEnrollment(ALEXANDRU_POPA).getSchoolClass().getId()).isEqualTo(CLASS_9A);
    }
}
