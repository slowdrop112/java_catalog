package ro.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.model.ClassSubject;
import ro.catalog.model.Enrollment;
import ro.catalog.model.SchoolYear;
import ro.catalog.model.Student;
import ro.catalog.model.Subject;
import ro.catalog.model.Teacher;
import ro.catalog.repository.ClassSubjectRepository;
import ro.catalog.repository.EnrollmentRepository;
import ro.catalog.repository.StudentRepository;
import ro.catalog.repository.SubjectRepository;
import ro.catalog.repository.TeacherRepository;

import java.time.LocalDate;

// The rule shared by grades and absences: on that date, the student was in a class that studied the subject
// that year, and the teacher is the one who taught it to that class.
@Component
public class TeachingRules {

    public record TeachingContext(Student student, Subject subject, Teacher teacher, SchoolYear schoolYear,
                                  Enrollment enrollment) {
    }

    private final StudentRepository students;
    private final SubjectRepository subjects;
    private final TeacherRepository teachers;
    private final EnrollmentRepository enrollments;
    private final ClassSubjectRepository classSubjects;
    private final SchoolYearService schoolYears;

    public TeachingRules(StudentRepository students, SubjectRepository subjects, TeacherRepository teachers,
                         EnrollmentRepository enrollments, ClassSubjectRepository classSubjects,
                         SchoolYearService schoolYears) {
        this.students = students;
        this.subjects = subjects;
        this.teachers = teachers;
        this.enrollments = enrollments;
        this.classSubjects = classSubjects;
        this.schoolYears = schoolYears;
    }

    public TeachingContext check(Integer studentId, Integer subjectId, Integer teacherId, LocalDate date) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> badRequest("Student " + studentId + " does not exist"));
        Subject subject = subjects.findById(subjectId)
                .orElseThrow(() -> badRequest("Subject " + subjectId + " does not exist"));
        Teacher teacher = teachers.findById(teacherId)
                .orElseThrow(() -> badRequest("Teacher " + teacherId + " does not exist"));

        if (date.isAfter(schoolYears.today())) {
            throw badRequest("The date " + date + " is in the future");
        }
        SchoolYear schoolYear = schoolYears.containing(date)
                .orElseThrow(() -> badRequest(date + " is not part of any school year"));
        if (schoolYear.isFinalized()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "School year " + schoolYear.getStartYear() + " is finalized and can no longer change");
        }

        Enrollment enrollment = enrollments.findCovering(studentId, date)
                .orElseThrow(() -> badRequest(student.getFullName() + " was not enrolled in any class on " + date));
        String className = enrollment.getSchoolClass().nameIn(schoolYear.getStartYear());

        ClassSubject classSubject = classSubjects.findBySchoolClassIdAndSubjectIdAndSchoolYear(
                        enrollment.getSchoolClass().getId(), subjectId, schoolYear.getStartYear())
                .orElseThrow(() -> badRequest("Class " + className + " does not study " + subject.getName()));
        if (!classSubject.getTeacher().getId().equals(teacherId)) {
            throw badRequest(subject.getName() + " in class " + className + " is taught by "
                    + classSubject.getTeacher().getFullName() + ", not " + teacher.getFullName());
        }
        return new TeachingContext(student, subject, teacher, schoolYear, enrollment);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
