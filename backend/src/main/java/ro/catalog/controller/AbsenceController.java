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
import ro.catalog.dto.AbsenceResponse;
import ro.catalog.dto.CreateAbsenceRequest;
import ro.catalog.dto.ExcusedRequest;
import ro.catalog.service.AbsenceService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AbsenceController {

    private final AbsenceService absenceService;

    public AbsenceController(AbsenceService absenceService) {
        this.absenceService = absenceService;
    }

    // GET /api/students/15/absences[?schoolYear=2025]
    @GetMapping("/students/{studentId}/absences")
    public List<AbsenceResponse> findForStudent(@PathVariable Integer studentId,
                                                @RequestParam(required = false) Integer schoolYear) {
        return absenceService.findForStudent(studentId, schoolYear);
    }

    // POST /api/absences -> 201
    @PostMapping("/absences")
    public ResponseEntity<AbsenceResponse> create(@Valid @RequestBody CreateAbsenceRequest request) {
        AbsenceResponse created = absenceService.create(request);
        return ResponseEntity.created(URI.create("/api/absences/" + created.id())).body(created);
    }

    // PUT /api/absences/3/excused  {"excused": true}
    @PutMapping("/absences/{id}/excused")
    public AbsenceResponse setExcused(@PathVariable Integer id, @Valid @RequestBody ExcusedRequest request) {
        return absenceService.setExcused(id, request.excused());
    }
}
