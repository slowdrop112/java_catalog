package ro.catalog.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ro.catalog.dto.AbsenceResponse;
import ro.catalog.dto.CreateAbsenceRequest;
import ro.catalog.model.Absence;
import ro.catalog.model.SchoolYear;
import ro.catalog.repository.AbsenceRepository;
import ro.catalog.repository.StudentRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class AbsenceService {

    private final AbsenceRepository absences;
    private final StudentRepository students;
    private final TeachingRules teachingRules;
    private final SchoolYearService schoolYears;

    public AbsenceService(AbsenceRepository absences, StudentRepository students, TeachingRules teachingRules,
                          SchoolYearService schoolYears) {
        this.absences = absences;
        this.students = students;
        this.teachingRules = teachingRules;
        this.schoolYears = schoolYears;
    }

    // a student's absences in one school year (the current one by default), newest first
    @Transactional(readOnly = true)
    public List<AbsenceResponse> findForStudent(Integer studentId, Integer schoolYear) {
        if (!students.existsById(studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student " + studentId + " not found");
        }
        SchoolYear year = schoolYear != null ? schoolYears.get(schoolYear) : schoolYears.current();
        return absences.findByStudentIdAndAbsentOnBetweenOrderByAbsentOnDesc(studentId,
                        year.getStartDate(), year.getEndDate())
                .stream()
                .map(AbsenceResponse::from)
                .toList();
    }

    @Transactional
    public AbsenceResponse create(CreateAbsenceRequest request) {
        LocalDate date = request.absentOn() != null ? request.absentOn() : schoolYears.today();
        TeachingRules.TeachingContext context = teachingRules.check(request.studentId(), request.subjectId(),
                request.teacherId(), date);
        SchoolYear year = context.schoolYear();
        if (year.isClosed() || !year.isInSession(date)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Absences are recorded on school days "
                    + "before the closing date (" + year.getClosingDate() + ") of an open school year");
        }

        Absence absence = absences.save(new Absence(context.student(), context.subject(), context.teacher(), date));
        return AbsenceResponse.from(absence);
    }

    // Excuse an absence (e.g. a medical note), or undo it; possible until the school year is finalized
    @Transactional
    public AbsenceResponse setExcused(Integer id, boolean excused) {
        Absence absence = absences.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Absence " + id + " not found"));
        SchoolYear year = schoolYears.containing(absence.getAbsentOn())
                .orElseThrow(() -> new IllegalStateException("Absence " + id + " is outside every school year"));
        if (year.isFinalized()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "School year " + year.getStartYear() + " is finalized; this absence can no longer change");
        }
        absence.setExcused(excused);
        return AbsenceResponse.from(absence);
    }
}
