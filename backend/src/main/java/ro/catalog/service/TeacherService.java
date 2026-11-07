package ro.catalog.service;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.ClassSummary;
import ro.catalog.dto.CreateTeacherRequest;
import ro.catalog.dto.TeacherClassResponse;
import ro.catalog.dto.TeacherResponse;
import ro.catalog.dto.UpdateTeacherRequest;
import ro.catalog.model.ClassSubject;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.Subject;
import ro.catalog.model.Teacher;
import ro.catalog.repository.AbsenceRepository;
import ro.catalog.repository.ClassSubjectRepository;
import ro.catalog.repository.GradeRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.SubjectRepository;
import ro.catalog.repository.TeacherRepository;
import ro.catalog.repository.UserRepository;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TeacherService {

    private final TeacherRepository teachers;
    private final UserRepository users;
    private final SubjectRepository subjects;
    private final SchoolClassRepository classes;
    private final ClassSubjectRepository classSubjects;
    private final GradeRepository grades;
    private final AbsenceRepository absences;
    private final SchoolYearService schoolYears;

    public TeacherService(TeacherRepository teachers, UserRepository users, SubjectRepository subjects,
                          SchoolClassRepository classes, ClassSubjectRepository classSubjects,
                          GradeRepository grades, AbsenceRepository absences, SchoolYearService schoolYears) {
        this.teachers = teachers;
        this.users = users;
        this.subjects = subjects;
        this.classes = classes;
        this.classSubjects = classSubjects;
        this.grades = grades;
        this.absences = absences;
        this.schoolYears = schoolYears;
    }

    // ponytail: loads every teacher and filters in memory; fine for one school, move the filters into
    // the query if this ever serves many schools
    @Transactional(readOnly = true)
    public List<TeacherResponse> findAll(Boolean homeroom, Boolean active) {
        int schoolYear = schoolYears.currentSchoolYear();
        Map<Integer, SchoolClass> homeroomClassByTeacher = classes.findActiveIn(schoolYear).stream()
                .collect(Collectors.toMap(c -> c.getHomeroomTeacher().getId(), Function.identity(), (a, b) -> a));

        return teachers.findAll(Sort.by("lastName", "firstName")).stream()
                .filter(t -> active == null || t.isActive() == active)
                .filter(t -> homeroom == null || homeroomClassByTeacher.containsKey(t.getId()) == homeroom)
                .map(t -> toResponse(t, homeroomClassByTeacher.get(t.getId()), schoolYear))
                .toList();
    }

    @Transactional(readOnly = true)
    public TeacherResponse findById(Integer id) {
        return toResponse(getTeacher(id));
    }

    // what the teacher teaches this school year, in which classes
    @Transactional(readOnly = true)
    public List<TeacherClassResponse> findClasses(Integer id) {
        getTeacher(id);
        return classSubjects.findByTeacherIdAndSchoolYear(id, schoolYears.currentSchoolYear()).stream()
                .sorted(Comparator.comparing((ClassSubject cs) -> -cs.getSchoolClass().getStartYear())
                        .thenComparing(cs -> cs.getSchoolClass().getSection())
                        .thenComparing(cs -> cs.getSubject().getName()))
                .map(TeacherClassResponse::from)
                .toList();
    }

    @Transactional
    public TeacherResponse create(CreateTeacherRequest request) {
        String email = request.email().strip();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email " + email + " is already used");
        }
        List<Subject> requested = getSubjects(request.subjectIds());
        requested.forEach(this::ensureActive);

        Teacher teacher = teachers.save(new Teacher(request.firstName().strip(), request.lastName().strip(),
                email, request.birthDate(), new HashSet<>(requested)));
        return toResponse(teacher);
    }

    @Transactional
    public TeacherResponse update(Integer id, UpdateTeacherRequest request) {
        Teacher teacher = getTeacher(id);
        String email = request.email().strip();
        if (users.existsByEmailAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email " + email + " is already used");
        }
        teacher.setFirstName(request.firstName().strip());
        teacher.setLastName(request.lastName().strip());
        teacher.setEmail(email);
        teacher.setBirthDate(request.birthDate());
        return toResponse(teacher);
    }

    // Replaces the list of subjects the teacher can teach. A subject can only be removed if the teacher has
    // no history with it (curriculum, grades or absences in any year): that history must stay intact.
    @Transactional
    public TeacherResponse updateSubjects(Integer id, Set<Integer> subjectIds) {
        Teacher teacher = getTeacher(id);
        List<Subject> requested = getSubjects(subjectIds);

        for (Subject current : teacher.getSubjects()) {
            if (!subjectIds.contains(current.getId()) && hasHistory(teacher.getId(), current.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, teacher.getFullName() + " already taught "
                        + current.getName() + " (it appears in curricula, grades or absences), so it cannot be removed");
            }
        }
        Set<Integer> currentIds = teacher.getSubjects().stream().map(Subject::getId).collect(Collectors.toSet());
        requested.stream().filter(s -> !currentIds.contains(s.getId())).forEach(this::ensureActive);

        // change only what differs, so the rows that stay in teacher_subjects are left untouched
        teacher.getSubjects().removeIf(s -> !subjectIds.contains(s.getId()));
        requested.stream().filter(s -> !currentIds.contains(s.getId())).forEach(teacher.getSubjects()::add);
        return toResponse(teacher);
    }

    // A teacher who leads or teaches a class this year must first be replaced there, then deactivated
    @Transactional
    public TeacherResponse setActive(Integer id, boolean active) {
        Teacher teacher = getTeacher(id);
        if (!active) {
            int schoolYear = schoolYears.currentSchoolYear();
            classes.findByHomeroomTeacherId(id).stream()
                    .filter(c -> c.getEndYear() > schoolYear) // a class that has not graduated yet
                    .findFirst()
                    .ifPresent(c -> {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, teacher.getFullName()
                                + " is homeroom teacher of class " + c.nameIn(schoolYear) + "; assign another one first");
                    });
            if (classSubjects.existsByTeacherIdAndSchoolYear(id, schoolYear)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, teacher.getFullName()
                        + " teaches classes this school year; assign other teachers first");
            }
        }
        teacher.setActive(active);
        return toResponse(teacher);
    }

    private boolean hasHistory(Integer teacherId, Integer subjectId) {
        return classSubjects.existsByTeacherIdAndSubjectId(teacherId, subjectId)
                || grades.existsByTeacherIdAndSubjectId(teacherId, subjectId)
                || absences.existsByTeacherIdAndSubjectId(teacherId, subjectId);
    }

    private List<Subject> getSubjects(Set<Integer> ids) {
        List<Subject> found = subjects.findAllById(ids);
        if (found.size() != ids.size()) {
            Set<Integer> foundIds = found.stream().map(Subject::getId).collect(Collectors.toSet());
            Set<Integer> missing = new HashSet<>(ids);
            missing.removeAll(foundIds);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subjects " + missing + " do not exist");
        }
        return found;
    }

    private void ensureActive(Subject subject) {
        if (!subject.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, subject.getName() + " is no longer taught");
        }
    }

    private Teacher getTeacher(Integer id) {
        return teachers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher " + id + " not found"));
    }

    private TeacherResponse toResponse(Teacher teacher) {
        int schoolYear = schoolYears.currentSchoolYear();
        SchoolClass homeroomClass = classes.findByHomeroomTeacherId(teacher.getId()).stream()
                .filter(c -> c.isActiveIn(schoolYear))
                .findFirst()
                .orElse(null);
        return toResponse(teacher, homeroomClass, schoolYear);
    }

    private TeacherResponse toResponse(Teacher teacher, SchoolClass homeroomClass, int schoolYear) {
        return TeacherResponse.from(teacher, homeroomClass == null ? null : ClassSummary.from(homeroomClass, schoolYear));
    }
}
