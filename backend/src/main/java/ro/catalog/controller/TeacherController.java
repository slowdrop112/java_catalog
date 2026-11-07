package ro.catalog.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ro.catalog.dto.ActiveRequest;
import ro.catalog.dto.CreateTeacherRequest;
import ro.catalog.dto.SubjectIdsRequest;
import ro.catalog.dto.TeacherClassResponse;
import ro.catalog.dto.TeacherResponse;
import ro.catalog.dto.UpdateTeacherRequest;
import ro.catalog.service.TeacherService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    // GET /api/teachers                -> all teachers
    // GET /api/teachers?homeroom=true  -> only homeroom teachers
    // GET /api/teachers?active=true    -> only active teachers (filters can be combined)
    @GetMapping
    public List<TeacherResponse> findAll(@RequestParam(required = false) Boolean homeroom,
                                         @RequestParam(required = false) Boolean active) {
        return teacherService.findAll(homeroom, active);
    }

    // GET /api/teachers/1
    @GetMapping("/{id}")
    public TeacherResponse findById(@PathVariable Integer id) {
        return teacherService.findById(id);
    }

    // GET /api/teachers/1/classes -> what they teach this year, in which classes
    @GetMapping("/{id}/classes")
    public List<TeacherClassResponse> findClasses(@PathVariable Integer id) {
        return teacherService.findClasses(id);
    }

    // POST /api/teachers -> 201
    @PostMapping
    public ResponseEntity<TeacherResponse> create(@Valid @RequestBody CreateTeacherRequest request) {
        TeacherResponse created = teacherService.create(request);
        return ResponseEntity.created(URI.create("/api/teachers/" + created.id())).body(created);
    }

    // PUT /api/teachers/1 -> personal data
    @PutMapping("/{id}")
    public TeacherResponse update(@PathVariable Integer id, @Valid @RequestBody UpdateTeacherRequest request) {
        return teacherService.update(id, request);
    }

    // PUT /api/teachers/1/subjects  {"subjectIds": [1, 3]}
    @PutMapping("/{id}/subjects")
    public TeacherResponse updateSubjects(@PathVariable Integer id, @Valid @RequestBody SubjectIdsRequest request) {
        return teacherService.updateSubjects(id, request.subjectIds());
    }

    // PUT /api/teachers/1/active  {"active": false}
    @PutMapping("/{id}/active")
    public TeacherResponse setActive(@PathVariable Integer id, @Valid @RequestBody ActiveRequest request) {
        return teacherService.setActive(id, request.active());
    }
}
