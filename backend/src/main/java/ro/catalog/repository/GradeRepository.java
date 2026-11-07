package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.catalog.model.Grade;
import ro.catalog.model.GradeType;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface GradeRepository extends JpaRepository<Grade, Integer> {

    // has any of these students received a grade at this subject in the period?
    boolean existsBySubjectIdAndStudentIdInAndGivenOnBetween(Integer subjectId, Collection<Integer> studentIds,
                                                             LocalDate from, LocalDate to);

    // has the teacher ever given a grade at this subject?
    boolean existsByTeacherIdAndSubjectId(Integer teacherId, Integer subjectId);

    List<Grade> findByStudentIdAndGivenOnBetweenOrderBySubjectNameAscGivenOnAsc(Integer studentId, LocalDate from,
                                                                               LocalDate to);

    // how many grades of a type a student has at a subject in one semester of a school year
    // (the date range selects the school year, the semester column the half of it)
    long countByStudentIdAndSubjectIdAndGradeTypeAndSemesterAndGivenOnBetween(Integer studentId, Integer subjectId,
                                                                              GradeType gradeType, Integer semester,
                                                                              LocalDate from, LocalDate to);
}
