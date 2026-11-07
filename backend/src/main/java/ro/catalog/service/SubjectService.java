package ro.catalog.service;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.CreateSubjectRequest;
import ro.catalog.dto.SubjectClassResponse;
import ro.catalog.dto.SubjectResponse;
import ro.catalog.dto.UpdateSubjectRequest;
import ro.catalog.dto.UserSummary;
import ro.catalog.model.ClassSubject;
import ro.catalog.model.Subject;
import ro.catalog.repository.ClassSubjectRepository;
import ro.catalog.repository.SubjectRepository;
import ro.catalog.repository.TeacherRepository;

import java.util.Comparator;
import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjects;
    private final TeacherRepository teachers;
    private final ClassSubjectRepository classSubjects;
    private final SchoolYearService schoolYears;

    public SubjectService(SubjectRepository subjects, TeacherRepository teachers,
                          ClassSubjectRepository classSubjects, SchoolYearService schoolYears) {
        this.subjects = subjects;
        this.teachers = teachers;
        this.classSubjects = classSubjects;
        this.schoolYears = schoolYears;
    }

    // all subjects, including deactivated ones (each has an "active" flag)
    @Transactional(readOnly = true)
    public List<SubjectResponse> findAll() {
        return subjects.findAll(Sort.by("name")).stream().map(SubjectResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SubjectResponse findById(Integer id) {
        return SubjectResponse.from(getSubject(id));
    }

    // the active teachers who can teach this subject: the choices when assigning it to a class
    @Transactional(readOnly = true)
    public List<UserSummary> findTeachers(Integer id) {
        getSubject(id);
        return teachers.findBySubjectsIdAndActiveTrueOrderByLastNameAscFirstNameAsc(id).stream()
                .map(UserSummary::from)
                .toList();
    }

    // the classes that study this subject this school year, and who teaches it in each
    @Transactional(readOnly = true)
    public List<SubjectClassResponse> findClasses(Integer id) {
        getSubject(id);
        return classSubjects.findBySubjectIdAndSchoolYear(id, schoolYears.currentSchoolYear()).stream()
                .sorted(Comparator.comparing((ClassSubject cs) -> -cs.getSchoolClass().getStartYear())
                        .thenComparing(cs -> cs.getSchoolClass().getSection()))
                .map(SubjectClassResponse::from)
                .toList();
    }

    @Transactional
    public SubjectResponse create(CreateSubjectRequest request) {
        String name = request.name().strip();
        if (subjects.existsByName(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject " + name + " already exists");
        }
        return SubjectResponse.from(subjects.save(new Subject(name)));
    }

    // rename, or deactivate (active = false): grades already given stay, but the subject can no longer
    // be added to a curriculum
    @Transactional
    public SubjectResponse update(Integer id, UpdateSubjectRequest request) {
        Subject subject = getSubject(id);
        String name = request.name().strip();
        if (subjects.existsByNameAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject " + name + " already exists");
        }
        subject.setName(name);
        subject.setActive(request.active());
        return SubjectResponse.from(subject);
    }

    private Subject getSubject(Integer id) {
        return subjects.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject " + id + " not found"));
    }
}
