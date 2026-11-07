package ro.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.CreateGradeRequest;
import ro.catalog.dto.GradeResponse;
import ro.catalog.model.Grade;
import ro.catalog.model.GradeType;
import ro.catalog.model.SchoolYear;
import ro.catalog.repository.GradeRepository;
import ro.catalog.repository.StudentRepository;
import ro.catalog.service.AverageCalculator.Status;
import ro.catalog.service.AverageCalculator.SubjectResult;

import java.time.LocalDate;
import java.util.List;

@Service
public class GradeService {

    private final GradeRepository grades;
    private final StudentRepository students;
    private final TeachingRules teachingRules;
    private final SchoolYearService schoolYears;
    private final AverageService averageService;

    public GradeService(GradeRepository grades, StudentRepository students, TeachingRules teachingRules,
                        SchoolYearService schoolYears, AverageService averageService) {
        this.grades = grades;
        this.students = students;
        this.teachingRules = teachingRules;
        this.schoolYears = schoolYears;
        this.averageService = averageService;
    }

    // a student's grades in one school year (the current one by default), by subject and date
    @Transactional(readOnly = true)
    public List<GradeResponse> findForStudent(Integer studentId, Integer schoolYear) {
        if (!students.existsById(studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student " + studentId + " not found");
        }
        SchoolYear year = schoolYear != null ? schoolYears.get(schoolYear) : schoolYears.current();
        return grades.findByStudentIdAndGivenOnBetweenOrderBySubjectNameAscGivenOnAsc(studentId,
                        year.getStartDate(), year.getEndDate())
                .stream()
                .map(GradeResponse::from)
                .toList();
    }

    @Transactional
    public GradeResponse create(CreateGradeRequest request) {
        LocalDate date = request.givenOn() != null ? request.givenOn() : schoolYears.today();
        TeachingRules.TeachingContext context = teachingRules.check(request.studentId(), request.subjectId(),
                request.teacherId(), date);
        SchoolYear year = context.schoolYear();

        Integer semester = request.type() == GradeType.REEXAM
                ? checkReexam(request, context, year, date)
                : checkSemesterGrade(request, context, year, date);

        Grade grade = grades.save(new Grade(context.student(), context.subject(), context.teacher(),
                request.score(), request.type(), semester, date));
        return GradeResponse.from(grade);
    }

    // A re-exam changes the annual average, so it belongs to no semester. It is given after the year is closed,
    // once per failed subject, to a student whose situation is complete and who failed at most 2 subjects.
    private Integer checkReexam(CreateGradeRequest request, TeachingRules.TeachingContext context, SchoolYear year,
                                LocalDate date) {
        if (request.semester() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A re-exam grade belongs to no semester");
        }
        if (!year.isClosed() || !year.isReexamPeriod(date)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Re-exam grades are given after the "
                    + "school year is closed, between " + year.getClosingDate() + " and " + year.getEndDate());
        }

        String who = context.student().getFullName() + " at " + context.subject().getName();
        AverageService.Situation situation = averageService.situation(context.student(), year);
        SubjectResult subject = situation.bySubjectId().get(request.subjectId());
        Status status = situation.yearResult().status();
        if (status == Status.INCOMPLETE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, context.student().getFullName()
                    + " has an incomplete situation; the missing grades come first");
        }
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, who + ": not part of the student's curriculum");
        }
        if (subject.reexamTaken()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, who + " already took the re-exam");
        }
        if (!subject.isFailed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Re-exams are only for a failed subject: " + who
                    + " has " + subject.finalAverage());
        }
        if (status == Status.REPEATING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, context.student().getFullName()
                    + " repeats the year (3 or more failed subjects), so there are no re-exams");
        }
        return null;
    }

    // Regular and exam grades always state their semester (1 or 2):
    // - during the year, the date must fall inside that semester;
    // - after the closing date, they only complete a semester that is still incomplete (fewer than 3 regular
    //   grades, or no exam).
    private Integer checkSemesterGrade(CreateGradeRequest request, TeachingRules.TeachingContext context,
                                       SchoolYear year, LocalDate date) {
        if (request.semester() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Regular and exam grades need a semester (1 or 2)");
        }
        int semester = request.semester();
        boolean completingAfterClose;
        if (!year.isClosed() && year.isInSession(date)) {
            if (year.semesterOf(date) != semester) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, date + " is not in semester " + semester
                        + " (semester 1: " + year.getStartDate() + " to " + year.getFirstSemesterEnd()
                        + ", semester 2: " + year.getSecondSemesterStart() + " to "
                        + year.getClosingDate().minusDays(1) + ")");
            }
            completingAfterClose = false;
        } else if (year.isClosed() && year.isReexamPeriod(date)) {
            completingAfterClose = true;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Regular and exam grades are given on school "
                    + "days before the closing date (" + year.getClosingDate() + "), or afterwards to complete "
                    + "an incomplete semester");
        }

        String who = context.student().getFullName() + " at " + context.subject().getName();
        if (request.type() == GradeType.EXAM && countInSemester(request, GradeType.EXAM, semester, year) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    who + " already has the exam grade of semester " + semester);
        }
        if (completingAfterClose && request.type() == GradeType.REGULAR
                && countInSemester(request, GradeType.REGULAR, semester, year) >= AverageCalculator.MIN_REGULAR_GRADES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, who + " already has " + AverageCalculator.MIN_REGULAR_GRADES
                    + " regular grades in semester " + semester + "; only missing grades can be added after closing");
        }
        return semester;
    }

    private long countInSemester(CreateGradeRequest request, GradeType type, int semester, SchoolYear year) {
        return grades.countByStudentIdAndSubjectIdAndGradeTypeAndSemesterAndGivenOnBetween(request.studentId(),
                request.subjectId(), type, semester, year.getStartDate(), year.getEndDate());
    }

    // Correct a mistyped score, while the school year still allows it
    @Transactional
    public GradeResponse updateScore(Integer id, Integer score) {
        Grade grade = grades.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grade " + id + " not found"));
        SchoolYear year = schoolYears.containing(grade.getGivenOn())
                .orElseThrow(() -> new IllegalStateException("Grade " + id + " is outside every school year"));

        boolean locked = grade.getGradeType() == GradeType.REEXAM ? year.isFinalized() : year.isClosed();
        if (locked) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "School year " + year.getStartYear() + " is closed; this grade can no longer change");
        }
        grade.setScore(score);
        return GradeResponse.from(grade);
    }
}
