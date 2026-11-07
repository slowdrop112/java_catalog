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
import ro.catalog.dto.CreateGradeRequest;
import ro.catalog.dto.GradeResponse;
import ro.catalog.dto.UpdateGradeRequest;
import ro.catalog.service.GradeService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class GradeController {

    private final GradeService gradeService;

    public GradeController(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    // GET /api/students/18/grades                 -> this school year's grades
    // GET /api/students/18/grades?schoolYear=2025 -> another school year
    @GetMapping("/students/{studentId}/grades")
    public List<GradeResponse> findForStudent(@PathVariable Integer studentId,
                                              @RequestParam(required = false) Integer schoolYear) {
        return gradeService.findForStudent(studentId, schoolYear);
    }

    // POST /api/grades -> 201
    @PostMapping("/grades")
    public ResponseEntity<GradeResponse> create(@Valid @RequestBody CreateGradeRequest request) {
        GradeResponse created = gradeService.create(request);
        return ResponseEntity.created(URI.create("/api/grades/" + created.id())).body(created);
    }

    // PUT /api/grades/5  {"score": 9} -> correct a mistyped score
    @PutMapping("/grades/{id}")
    public GradeResponse updateScore(@PathVariable Integer id, @Valid @RequestBody UpdateGradeRequest request) {
        return gradeService.updateScore(id, request.score());
    }
}
