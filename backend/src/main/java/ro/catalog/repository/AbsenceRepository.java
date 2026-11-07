package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.catalog.model.Absence;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Integer> {

    boolean existsBySubjectIdAndStudentIdInAndAbsentOnBetween(Integer subjectId, Collection<Integer> studentIds,
                                                              LocalDate from, LocalDate to);

    boolean existsByTeacherIdAndSubjectId(Integer teacherId, Integer subjectId);

    List<Absence> findByStudentIdAndAbsentOnBetweenOrderByAbsentOnDesc(Integer studentId, LocalDate from,
                                                                       LocalDate to);
}
