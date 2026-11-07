package ro.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.ClassSummary;
import ro.catalog.dto.RankingEntry;
import ro.catalog.dto.StudentAveragesResponse;
import ro.catalog.dto.SubjectAverages;
import ro.catalog.dto.UserSummary;
import ro.catalog.model.ClassSubject;
import ro.catalog.model.Enrollment;
import ro.catalog.model.Grade;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.SchoolYear;
import ro.catalog.model.Student;
import ro.catalog.repository.ClassSubjectRepository;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.GradeRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.StudentRepository;
import ro.catalog.service.AverageCalculator.ScoredGrade;
import ro.catalog.service.AverageCalculator.SubjectResult;
import ro.catalog.service.AverageCalculator.YearResult;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Loads grades and curricula from the database and runs them through AverageCalculator.
// Averages are always computed from the grades, so a new grade (e.g. a re-exam) shows up immediately.
@Service
public class AverageService {

    private final StudentRepository students;
    private final SchoolClassRepository classes;
    private final EnrollmentRepository enrollments;
    private final ClassSubjectRepository classSubjects;
    private final GradeRepository grades;
    private final SchoolYearService schoolYears;

    public AverageService(StudentRepository students, SchoolClassRepository classes, EnrollmentRepository enrollments,
                          ClassSubjectRepository classSubjects, GradeRepository grades,
                          SchoolYearService schoolYears) {
        this.students = students;
        this.classes = classes;
        this.enrollments = enrollments;
        this.classSubjects = classSubjects;
        this.grades = grades;
        this.schoolYears = schoolYears;
    }

    // one student's school year (the current one by default)
    @Transactional(readOnly = true)
    public StudentAveragesResponse forStudent(Integer studentId, Integer schoolYear) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student " + studentId + " not found"));
        SchoolYear year = schoolYear != null ? schoolYears.get(schoolYear) : schoolYears.current();
        SchoolClass schoolClass = classInYear(student, year);
        if (schoolClass == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    student.getFullName() + " was not enrolled in school year " + year.getStartYear());
        }
        return compute(student, schoolClass, year, curriculum(schoolClass, year));
    }

    // The class catalog for a school year (the current one by default): every student who belonged to the class
    // that year (including those who left during it), with every subject
    @Transactional(readOnly = true)
    public List<StudentAveragesResponse> forClass(Integer classId, Integer schoolYear) {
        SchoolClass schoolClass = classes.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class " + classId + " not found"));
        SchoolYear year = schoolYear != null ? schoolYears.get(schoolYear) : schoolYears.current();
        List<ClassSubject> curriculum = curriculum(schoolClass, year);

        return enrollments.findBySchoolClassId(classId).stream()
                .map(Enrollment::getStudent)
                .distinct()
                .filter(student -> {
                    SchoolClass classThatYear = classInYear(student, year);
                    return classThatYear != null && classThatYear.getId().equals(classId);
                })
                .sorted(Comparator.comparing(Student::getLastName).thenComparing(Student::getFirstName))
                .map(student -> compute(student, schoolClass, year, curriculum))
                .toList();
    }

    // the class ranking by general average; students without a general average yet come last, unranked
    @Transactional(readOnly = true)
    public List<RankingEntry> ranking(Integer classId, Integer schoolYear) {
        List<StudentAveragesResponse> catalog = new ArrayList<>(forClass(classId, schoolYear));
        catalog.sort(Comparator.comparing(StudentAveragesResponse::generalAverage,
                Comparator.nullsLast(Comparator.reverseOrder())));

        List<RankingEntry> ranking = new ArrayList<>();
        for (int i = 0; i < catalog.size(); i++) {
            StudentAveragesResponse current = catalog.get(i);
            Integer place = null;
            if (current.generalAverage() != null) {
                // ties share a place: 9.00, 8.50, 8.50, 8.00 -> 1, 2, 2, 4
                boolean tie = i > 0 && ranking.get(i - 1).place() != null
                        && current.generalAverage().compareTo(catalog.get(i - 1).generalAverage()) == 0;
                place = tie ? ranking.get(i - 1).place() : i + 1;
            }
            ranking.add(new RankingEntry(place, current.student(), current.generalAverage(), current.status()));
        }
        return ranking;
    }

    // A student's year as plain results, for the business rules (re-exams, finalizing the year)
    public record Situation(SchoolClass schoolClass, Map<Integer, SubjectResult> bySubjectId, YearResult yearResult) {
    }

    // null if the student was not enrolled that school year
    @Transactional(readOnly = true)
    public Situation situation(Student student, SchoolYear year) {
        SchoolClass schoolClass = classInYear(student, year);
        if (schoolClass == null) {
            return null;
        }
        Computed computed = computeAll(student, year, curriculum(schoolClass, year));
        return new Situation(schoolClass, computed.bySubjectId(), computed.yearResult());
    }

    private record Computed(List<SubjectAverages> subjects, Map<Integer, SubjectResult> bySubjectId,
                            YearResult yearResult) {
    }

    private StudentAveragesResponse compute(Student student, SchoolClass schoolClass, SchoolYear year,
                                            List<ClassSubject> curriculum) {
        Computed computed = computeAll(student, year, curriculum);
        return new StudentAveragesResponse(UserSummary.from(student), ClassSummary.from(schoolClass, year.getStartYear()),
                year.getStartYear(), computed.subjects(), computed.yearResult().status(),
                computed.yearResult().generalAverage());
    }

    private Computed computeAll(Student student, SchoolYear year, List<ClassSubject> curriculum) {
        Map<Integer, List<Grade>> gradesBySubject = grades
                .findByStudentIdAndGivenOnBetweenOrderBySubjectNameAscGivenOnAsc(student.getId(),
                        year.getStartDate(), year.getEndDate())
                .stream()
                .collect(Collectors.groupingBy(g -> g.getSubject().getId()));

        List<SubjectAverages> subjects = new ArrayList<>();
        Map<Integer, SubjectResult> bySubjectId = new LinkedHashMap<>();
        // ponytail: grades at subjects outside the final class's curriculum (after a change of profile) are ignored
        for (ClassSubject classSubject : curriculum) {
            List<Grade> subjectGrades = gradesBySubject.getOrDefault(classSubject.getSubject().getId(), List.of());
            SubjectResult result = AverageCalculator.subjectResult(subjectGrades.stream()
                    .map(g -> new ScoredGrade(g.getGradeType(), g.getSemester(), g.getScore()))
                    .toList());
            bySubjectId.put(classSubject.getSubject().getId(), result);
            subjects.add(SubjectAverages.from(classSubject.getSubject(), subjectGrades, result));
        }
        return new Computed(subjects, bySubjectId, AverageCalculator.yearResult(bySubjectId.values()));
    }

    private List<ClassSubject> curriculum(SchoolClass schoolClass, SchoolYear year) {
        return classSubjects.findBySchoolClassIdAndSchoolYearOrderBySubjectName(schoolClass.getId(), year.getStartYear());
    }

    // The class the student belongs to for that school year: the last one they joined by the end of the year
    // (or by today, if the year is still running). null if they were not enrolled that year.
    private SchoolClass classInYear(Student student, SchoolYear year) {
        LocalDate today = schoolYears.today();
        LocalDate reference = today.isBefore(year.getEndDate()) ? today : year.getEndDate();
        return enrollments.findByStudentIdOrderByStartDate(student.getId()).stream()
                .filter(e -> !e.getStartDate().isAfter(reference))
                .filter(e -> e.getEndDate() == null || !e.getEndDate().isBefore(year.getStartDate()))
                .reduce((earlier, later) -> later)
                .map(Enrollment::getSchoolClass)
                .orElse(null);
    }
}
