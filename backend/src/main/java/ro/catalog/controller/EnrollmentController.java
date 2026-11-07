package ro.catalog.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.catalog.dto.ClassChangeRequest;
import ro.catalog.dto.DepartureRequest;
import ro.catalog.dto.EnrollmentResponse;
import ro.catalog.dto.StudentResponse;
import ro.catalog.service.EnrollmentService;

import java.util.List;

// A student's moves. These are actions with business rules, so each has its own endpoint
// ("change class", "depart") instead of letting clients edit enrollment rows directly.
@RestController
@RequestMapping("/api/students/{studentId}")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    // GET /api/students/12/enrollments -> the student's history, oldest first
    @GetMapping("/enrollments")
    public List<EnrollmentResponse> findHistory(@PathVariable Integer studentId) {
        return enrollmentService.findHistory(studentId);
    }

    // POST /api/students/13/class-change  {"classId": 1}
    @PostMapping("/class-change")
    public StudentResponse changeClass(@PathVariable Integer studentId, @Valid @RequestBody ClassChangeRequest request) {
        return enrollmentService.changeClass(studentId, request.classId(), request.date());
    }

    // POST /api/students/13/departure  {"reason": "TRANSFERRED_OUT"}
    @PostMapping("/departure")
    public StudentResponse depart(@PathVariable Integer studentId, @Valid @RequestBody DepartureRequest request) {
        return enrollmentService.depart(studentId, request.reason(), request.date());
    }
}
