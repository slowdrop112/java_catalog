package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.catalog.model.ClassSubject;

import java.util.List;
import java.util.Optional;

public interface ClassSubjectRepository extends JpaRepository<ClassSubject, Integer> {

    // the curriculum of a class in one school year
    List<ClassSubject> findBySchoolClassIdAndSchoolYearOrderBySubjectName(Integer classId, Integer schoolYear);

    // the classes that study a subject in one school year
    List<ClassSubject> findBySubjectIdAndSchoolYear(Integer subjectId, Integer schoolYear);

    Optional<ClassSubject> findBySchoolClassIdAndSubjectIdAndSchoolYear(Integer classId, Integer subjectId,
                                                                         Integer schoolYear);

    // what a teacher teaches in one school year
    List<ClassSubject> findByTeacherIdAndSchoolYear(Integer teacherId, Integer schoolYear);

    boolean existsByTeacherIdAndSchoolYear(Integer teacherId, Integer schoolYear);

    // has the teacher ever been assigned this subject in any class, in any year?
    boolean existsByTeacherIdAndSubjectId(Integer teacherId, Integer subjectId);
}
