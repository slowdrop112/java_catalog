package ro.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.catalog.model.Teacher;

import java.util.List;

public interface TeacherRepository extends JpaRepository<Teacher, Integer> {

    // active teachers qualified for a subject ("subjects.id" walks the teacher_subjects many-to-many)
    List<Teacher> findBySubjectsIdAndActiveTrueOrderByLastNameAscFirstNameAsc(Integer subjectId);
}
