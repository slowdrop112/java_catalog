package ro.catalog.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.catalog.dto.CreateSubjectRequest;
import ro.catalog.dto.SubjectClassResponse;
import ro.catalog.dto.SubjectResponse;
import ro.catalog.dto.UpdateSubjectRequest;
import ro.catalog.dto.UserSummary;
import ro.catalog.service.SubjectService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    // GET /api/subjects
    @GetMapping
    public List<SubjectResponse> findAll() {
        return subjectService.findAll();
    }

    // GET /api/subjects/1
    @GetMapping("/{id}")
    public SubjectResponse findById(@PathVariable Integer id) {
        return subjectService.findById(id);
    }

    // GET /api/subjects/1/teachers -> who can teach it
    @GetMapping("/{id}/teachers")
    public List<UserSummary> findTeachers(@PathVariable Integer id) {
        return subjectService.findTeachers(id);
    }

    // GET /api/subjects/1/classes -> which classes study it this year, and with whom
    @GetMapping("/{id}/classes")
    public List<SubjectClassResponse> findClasses(@PathVariable Integer id) {
        return subjectService.findClasses(id);
    }

    // POST /api/subjects -> 201
    @PostMapping
    public ResponseEntity<SubjectResponse> create(@Valid @RequestBody CreateSubjectRequest request) {
        SubjectResponse created = subjectService.create(request);
        return ResponseEntity.created(URI.create("/api/subjects/" + created.id())).body(created);
    }

    // PUT /api/subjects/1 -> rename or (de)activate
    @PutMapping("/{id}")
    public SubjectResponse update(@PathVariable Integer id, @Valid @RequestBody UpdateSubjectRequest request) {
        return subjectService.update(id, request);
    }
}
