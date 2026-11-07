package ro.catalog.service;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.CreateStudentRequest;
import ro.catalog.dto.StudentResponse;
import ro.catalog.dto.UpdateStudentRequest;
import ro.catalog.model.Enrollment;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.StartReason;
import ro.catalog.model.Student;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.StudentRepository;
import ro.catalog.repository.UserRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Business rules for students. Controllers call this; this calls the repositories.
@Service
public class StudentService {

    private final StudentRepository students;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final SchoolClassRepository classes;
    private final SchoolYearService schoolYears;
    private final Clock clock;

    // Spring passes these in automatically (dependency injection)
    public StudentService(StudentRepository students, UserRepository users, EnrollmentRepository enrollments,
                          SchoolClassRepository classes, SchoolYearService schoolYears, Clock clock) {
        this.students = students;
        this.users = users;
        this.enrollments = enrollments;
        this.classes = classes;
        this.schoolYears = schoolYears;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> findAll(String search) {
        List<Student> found = (search == null || search.isBlank())
                ? students.findAll(Sort.by("lastName", "firstName"))
                : students.search(search.strip());

        // one query for all current classes instead of one query per student
        Map<Integer, Enrollment> openByStudentId = enrollments.findByEndDateIsNull().stream()
                .collect(Collectors.toMap(e -> e.getStudent().getId(), Function.identity()));
        int schoolYear = currentSchoolYear();

        return found.stream()
                .map(s -> StudentResponse.from(s, openByStudentId.get(s.getId()), schoolYear))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse findById(Integer id) {
        Student student = getStudent(id);
        return toResponse(student);
    }

    // Creating the student and enrolling them happen together or not at all (one transaction)
    @Transactional
    public StudentResponse create(CreateStudentRequest request) {
        if (request.startReason() != StartReason.ADMITTED && request.startReason() != StartReason.TRANSFERRED_IN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A new student is either ADMITTED or TRANSFERRED_IN");
        }
        String email = request.email().strip();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email " + email + " is already used");
        }
        String registrationNumber = request.registrationNumber().strip();
        if (students.existsByRegistrationNumber(registrationNumber)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Registration number " + registrationNumber + " is already used");
        }
        SchoolClass schoolClass = classes.findById(request.classId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Class " + request.classId() + " does not exist"));
        int schoolYear = currentSchoolYear();
        if (!schoolClass.isActiveIn(schoolYear)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Class " + request.classId() + " has no students in school year " + schoolYear);
        }

        Student student = students.save(new Student(request.firstName().strip(), request.lastName().strip(), email,
                request.birthDate(), request.fatherInitial().strip(), registrationNumber));
        LocalDate startDate = request.startDate() != null ? request.startDate() : LocalDate.now(clock);
        Enrollment enrollment = enrollments.save(
                new Enrollment(student, schoolClass, startDate, request.startReason()));

        return StudentResponse.from(student, enrollment, schoolYear);
    }

    @Transactional
    public StudentResponse update(Integer id, UpdateStudentRequest request) {
        Student student = getStudent(id);
        String email = request.email().strip();
        if (users.existsByEmailAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email " + email + " is already used");
        }

        // no save() needed: changes to an entity loaded in a transaction are written at commit
        student.setFirstName(request.firstName().strip());
        student.setLastName(request.lastName().strip());
        student.setFatherInitial(request.fatherInitial().strip());
        student.setEmail(email);
        student.setBirthDate(request.birthDate());

        return toResponse(student);
    }

    private Student getStudent(Integer id) {
        return students.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student " + id + " not found"));
    }

    private StudentResponse toResponse(Student student) {
        Enrollment open = enrollments.findByStudentIdAndEndDateIsNull(student.getId()).orElse(null);
        return StudentResponse.from(student, open, currentSchoolYear());
    }

    private int currentSchoolYear() {
        return schoolYears.currentSchoolYear();
    }
}
