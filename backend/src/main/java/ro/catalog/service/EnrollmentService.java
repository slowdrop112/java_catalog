package ro.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.EnrollmentResponse;
import ro.catalog.dto.StudentResponse;
import ro.catalog.model.EndReason;
import ro.catalog.model.Enrollment;
import ro.catalog.model.SchoolClass;
import ro.catalog.model.StartReason;
import ro.catalog.model.Student;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.SchoolClassRepository;
import ro.catalog.repository.StudentRepository;

import java.time.LocalDate;
import java.util.List;

// Moves of a student during their studies. Repeating a year and graduating are done when a school year
// is finalized; arriving from another school is POST /api/students with startReason TRANSFERRED_IN.
@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final StudentRepository students;
    private final SchoolClassRepository classes;
    private final SchoolYearService schoolYears;

    public EnrollmentService(EnrollmentRepository enrollments, StudentRepository students,
                             SchoolClassRepository classes, SchoolYearService schoolYears) {
        this.enrollments = enrollments;
        this.students = students;
        this.classes = classes;
        this.schoolYears = schoolYears;
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> findHistory(Integer studentId) {
        getStudent(studentId);
        return enrollments.findByStudentIdOrderByStartDate(studentId).stream().map(EnrollmentResponse::from).toList();
    }

    // e.g. 10B -> 10A: closes the current period and opens a new one, in one transaction
    @Transactional
    public StudentResponse changeClass(Integer studentId, Integer classId, LocalDate requestedDate) {
        Student student = getStudent(studentId);
        Enrollment current = getOpenEnrollment(student);
        LocalDate date = checkDate(requestedDate, current);
        int schoolYear = schoolYears.currentSchoolYear();

        SchoolClass newClass = classes.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Class " + classId + " does not exist"));
        SchoolClass oldClass = current.getSchoolClass();
        if (newClass.getId().equals(oldClass.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    student.getFullName() + " is already in class " + oldClass.nameIn(schoolYear));
        }
        if (!newClass.getStartYear().equals(oldClass.getStartYear())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A class change stays in the same grade level: "
                    + oldClass.nameIn(schoolYear) + " -> " + newClass.nameIn(schoolYear) + " is not allowed");
        }

        current.close(date, EndReason.CHANGED_CLASS);
        // Hibernate would send the INSERT of the new period before the UPDATE that closes the old one, and for a
        // moment the student would have two open enrollments, which the database's UNIQUE rule rejects.
        // flush() sends the UPDATE now, so the old period is closed first.
        enrollments.flush();
        Enrollment next = enrollments.save(new Enrollment(student, newClass, date, StartReason.CHANGED_CLASS));

        return StudentResponse.from(student, next, schoolYear);
    }

    // The student leaves the school: the enrollment is closed, the student and their history stay
    @Transactional
    public StudentResponse depart(Integer studentId, EndReason reason, LocalDate requestedDate) {
        if (reason != EndReason.TRANSFERRED_OUT && reason != EndReason.WITHDRAWN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A student leaves as TRANSFERRED_OUT or WITHDRAWN");
        }
        Student student = getStudent(studentId);
        Enrollment current = getOpenEnrollment(student);
        current.close(checkDate(requestedDate, current), reason);
        return StudentResponse.from(student, null, schoolYears.currentSchoolYear());
    }

    private LocalDate checkDate(LocalDate requestedDate, Enrollment current) {
        LocalDate today = schoolYears.today();
        LocalDate date = requestedDate != null ? requestedDate : today;
        if (date.isAfter(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The date " + date + " is in the future");
        }
        if (date.isBefore(current.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The date " + date + " is before the student joined the class (" + current.getStartDate() + ")");
        }
        return date;
    }

    private Enrollment getOpenEnrollment(Student student) {
        return enrollments.findByStudentIdAndEndDateIsNull(student.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        student.getFullName() + " is not enrolled in any class"));
    }

    private Student getStudent(Integer id) {
        return students.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student " + id + " not found"));
    }
}
