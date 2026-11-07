package ro.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.ClassResponse;
import ro.catalog.dto.ClassSubjectResponse;
import ro.catalog.dto.CreateClassRequest;
import ro.catalog.dto.StudentResponse;
import ro.catalog.model.ClassSubject;
import ro.catalog.model.Enrollment;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.SchoolYear;
import ro.catalog.model.Subject;
import ro.catalog.model.Teacher;
import ro.catalog.repository.AbsenceRepository;
import ro.catalog.repository.ClassSubjectRepository;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.GradeRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.SubjectRepository;
import ro.catalog.repository.TeacherRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SchoolClassService {

    // High school lasts 4 years (9th-12th grade)
    private static final int YEARS_OF_STUDY = 4;

    private final SchoolClassRepository classes;
    private final EnrollmentRepository enrollments;
    private final ClassSubjectRepository classSubjects;
    private final TeacherRepository teachers;
    private final SubjectRepository subjects;
    private final GradeRepository grades;
    private final AbsenceRepository absences;
    private final SchoolYearService schoolYears;

    public SchoolClassService(SchoolClassRepository classes, EnrollmentRepository enrollments,
                              ClassSubjectRepository classSubjects, TeacherRepository teachers,
                              SubjectRepository subjects, GradeRepository grades, AbsenceRepository absences,
                              SchoolYearService schoolYears) {
        this.classes = classes;
        this.enrollments = enrollments;
        this.classSubjects = classSubjects;
        this.teachers = teachers;
        this.subjects = subjects;
        this.grades = grades;
        this.absences = absences;
        this.schoolYears = schoolYears;
    }

    // the classes that have students this school year, each with its current number of students
    @Transactional(readOnly = true)
    public List<ClassResponse> findActive() {
        int schoolYear = schoolYears.currentSchoolYear();
        Map<Integer, Long> studentsPerClass = enrollments.findByEndDateIsNull().stream()
                .collect(Collectors.groupingBy(e -> e.getSchoolClass().getId(), Collectors.counting()));

        return classes.findActiveIn(schoolYear).stream()
                .map(c -> ClassResponse.from(c, schoolYear, studentsPerClass.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    // any class, including graduated ones (the archive)
    @Transactional(readOnly = true)
    public ClassResponse findById(Integer id) {
        return toResponse(getClass(id));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> findStudents(Integer id) {
        getClass(id);
        int schoolYear = schoolYears.currentSchoolYear();
        return enrollments.findBySchoolClassIdAndEndDateIsNull(id).stream()
                .sorted(Comparator.comparing((Enrollment e) -> e.getStudent().getLastName())
                        .thenComparing(e -> e.getStudent().getFirstName()))
                .map(e -> StudentResponse.from(e.getStudent(), e, schoolYear))
                .toList();
    }

    // what the class studies this school year and who teaches each subject
    @Transactional(readOnly = true)
    public List<ClassSubjectResponse> findSubjects(Integer id) {
        getClass(id);
        return classSubjects.findBySchoolClassIdAndSchoolYearOrderBySubjectName(id, schoolYears.currentSchoolYear())
                .stream()
                .map(ClassSubjectResponse::from)
                .toList();
    }

    // a new cohort's class (usually created every September for the new 9th grade, or in advance for next year)
    @Transactional
    public ClassResponse create(CreateClassRequest request) {
        int currentYear = schoolYears.currentSchoolYear();
        if (request.startYear() < currentYear) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A new class cannot start in a past school year (" + request.startYear() + ")");
        }
        if (classes.existsBySectionAndStartYear(request.section(), request.startYear())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Class " + request.section() + " of cohort " + request.startYear() + " already exists");
        }
        int endYear = request.startYear() + YEARS_OF_STUDY;
        Teacher homeroomTeacher = getActiveTeacher(request.homeroomTeacherId());
        ensureFreeAsHomeroomTeacher(homeroomTeacher, request.startYear(), endYear, null);

        SchoolClass created = classes.save(new SchoolClass(request.section(), request.specialization().strip(),
                request.startYear(), endYear, homeroomTeacher));
        return toResponse(created);
    }

    @Transactional
    public ClassResponse changeHomeroomTeacher(Integer id, Integer teacherId) {
        SchoolClass schoolClass = getClass(id);
        int currentYear = schoolYears.currentSchoolYear();
        if (schoolClass.getEndYear() <= currentYear) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Class " + id + " has already graduated");
        }
        Teacher teacher = getActiveTeacher(teacherId);
        // only the years still ahead of the class matter for the new teacher
        ensureFreeAsHomeroomTeacher(teacher, Math.max(currentYear, schoolClass.getStartYear()),
                schoolClass.getEndYear(), id);

        schoolClass.setHomeroomTeacher(teacher);
        return toResponse(schoolClass);
    }

    // Adds the subject to the class's curriculum for this school year, or changes who teaches it
    @Transactional
    public ClassSubjectResponse assignSubject(Integer classId, Integer subjectId, Integer teacherId) {
        SchoolClass schoolClass = getClass(classId);
        int schoolYear = schoolYears.currentSchoolYear();
        if (!schoolClass.isActiveIn(schoolYear)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Class " + classId + " has no students in school year " + schoolYear);
        }
        Subject subject = subjects.findById(subjectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Subject " + subjectId + " not found"));
        Teacher teacher = getActiveTeacher(teacherId);
        if (teacher.getSubjects().stream().noneMatch(s -> s.getId().equals(subjectId))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    teacher.getFullName() + " does not teach " + subject.getName());
        }

        ClassSubject assignment = classSubjects
                .findBySchoolClassIdAndSubjectIdAndSchoolYear(classId, subjectId, schoolYear)
                .orElse(null);
        if (assignment == null) {
            if (!subject.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        subject.getName() + " is no longer taught and cannot be added to a curriculum");
            }
            assignment = classSubjects.save(new ClassSubject(schoolClass, subject, schoolYear, teacher));
        } else {
            assignment.setTeacher(teacher);
        }
        return ClassSubjectResponse.from(assignment);
    }

    // Removes a subject from this year's curriculum; only allowed while nothing has been recorded for it yet
    @Transactional
    public void removeSubject(Integer classId, Integer subjectId) {
        getClass(classId);
        SchoolYear schoolYear = schoolYears.current();
        ClassSubject assignment = classSubjects
                .findBySchoolClassIdAndSubjectIdAndSchoolYear(classId, subjectId, schoolYear.getStartYear())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Class " + classId + " does not study subject " + subjectId + " this year"));

        Set<Integer> studentIds = enrollments.findBySchoolClassId(classId).stream()
                .map(e -> e.getStudent().getId())
                .collect(Collectors.toSet());
        boolean hasRecords = !studentIds.isEmpty() && (
                grades.existsBySubjectIdAndStudentIdInAndGivenOnBetween(subjectId, studentIds,
                        schoolYear.getStartDate(), schoolYear.getEndDate())
                || absences.existsBySubjectIdAndStudentIdInAndAbsentOnBetween(subjectId, studentIds,
                        schoolYear.getStartDate(), schoolYear.getEndDate()));
        if (hasRecords) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Grades or absences were already recorded for this subject in class " + classId);
        }
        classSubjects.delete(assignment);
    }

    // A teacher can be homeroom teacher of at most one class at a time: no other class of theirs may have
    // students in any of the years [fromYear, toYear). A teacher whose class graduates can take a new 9th grade.
    private void ensureFreeAsHomeroomTeacher(Teacher teacher, int fromYear, int toYear, Integer exceptClassId) {
        classes.findByHomeroomTeacherId(teacher.getId()).stream()
                .filter(c -> !c.getId().equals(exceptClassId))
                .filter(c -> c.getStartYear() < toYear && fromYear < c.getEndYear())
                .findFirst()
                .ifPresent(c -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, teacher.getFullName()
                            + " is already homeroom teacher of class " + c.getSection() + " "
                            + c.getStartYear() + "-" + c.getEndYear());
                });
    }

    private Teacher getActiveTeacher(Integer id) {
        Teacher teacher = teachers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Teacher " + id + " does not exist"));
        if (!teacher.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, teacher.getFullName() + " is not active");
        }
        return teacher;
    }

    private ClassResponse toResponse(SchoolClass schoolClass) {
        long studentCount = enrollments.findBySchoolClassIdAndEndDateIsNull(schoolClass.getId()).size();
        return ClassResponse.from(schoolClass, schoolYears.currentSchoolYear(), studentCount);
    }

    private SchoolClass getClass(Integer id) {
        return classes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class " + id + " not found"));
    }
}
