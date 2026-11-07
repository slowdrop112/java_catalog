package ro.catalog.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.catalog.dto.ClassResponse;
import ro.catalog.dto.ClassSubjectResponse;
import ro.catalog.dto.CreateClassRequest;
import ro.catalog.dto.StudentResponse;
import ro.catalog.dto.TeacherIdRequest;
import ro.catalog.service.SchoolClassService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class SchoolClassController {

    private final SchoolClassService schoolClassService;

    public SchoolClassController(SchoolClassService schoolClassService) {
        this.schoolClassService = schoolClassService;
    }

    // GET /api/classes -> the classes of the current school year
    @GetMapping
    public List<ClassResponse> findActive() {
        return schoolClassService.findActive();
    }

    // GET /api/classes/1
    @GetMapping("/{id}")
    public ClassResponse findById(@PathVariable Integer id) {
        return schoolClassService.findById(id);
    }

    // GET /api/classes/1/students -> the students currently in the class
    @GetMapping("/{id}/students")
    public List<StudentResponse> findStudents(@PathVariable Integer id) {
        return schoolClassService.findStudents(id);
    }

    // GET /api/classes/1/subjects -> this year's subjects and their teachers
    @GetMapping("/{id}/subjects")
    public List<ClassSubjectResponse> findSubjects(@PathVariable Integer id) {
        return schoolClassService.findSubjects(id);
    }

    // POST /api/classes -> 201
    @PostMapping
    public ResponseEntity<ClassResponse> create(@Valid @RequestBody CreateClassRequest request) {
        ClassResponse created = schoolClassService.create(request);
        return ResponseEntity.created(URI.create("/api/classes/" + created.id())).body(created);
    }

    // PUT /api/classes/1/homeroom-teacher  {"teacherId": 3}
    @PutMapping("/{id}/homeroom-teacher")
    public ClassResponse changeHomeroomTeacher(@PathVariable Integer id,
                                               @Valid @RequestBody TeacherIdRequest request) {
        return schoolClassService.changeHomeroomTeacher(id, request.teacherId());
    }

    // PUT /api/classes/1/subjects/7  {"teacherId": 3} -> add the subject to this year's curriculum, or change its teacher
    @PutMapping("/{id}/subjects/{subjectId}")
    public ClassSubjectResponse assignSubject(@PathVariable Integer id, @PathVariable Integer subjectId,
                                              @Valid @RequestBody TeacherIdRequest request) {
        return schoolClassService.assignSubject(id, subjectId, request.teacherId());
    }

    // DELETE /api/classes/1/subjects/7 -> 204; refused once grades or absences exist for it this year
    @DeleteMapping("/{id}/subjects/{subjectId}")
    public ResponseEntity<Void> removeSubject(@PathVariable Integer id, @PathVariable Integer subjectId) {
        schoolClassService.removeSubject(id, subjectId);
        return ResponseEntity.noContent().build();
    }
}
