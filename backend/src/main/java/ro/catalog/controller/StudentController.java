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
import ro.catalog.dto.CreateStudentRequest;
import ro.catalog.dto.StudentResponse;
import ro.catalog.dto.UpdateStudentRequest;
import ro.catalog.service.StudentService;

import java.net.URI;
import java.util.List;

// HTTP layer only: reads the request, calls the service, returns JSON. No business rules here.
@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // GET /api/students            -> all students
    // GET /api/students?search=pop -> students whose name or registration number contains "pop"
    @GetMapping
    public List<StudentResponse> findAll(@RequestParam(required = false) String search) {
        return studentService.findAll(search);
    }

    // GET /api/students/18
    @GetMapping("/{id}")
    public StudentResponse findById(@PathVariable Integer id) {
        return studentService.findById(id);
    }

    // POST /api/students -> 201 Created, with a Location header pointing to the new student
    @PostMapping
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody CreateStudentRequest request) {
        StudentResponse created = studentService.create(request);
        return ResponseEntity.created(URI.create("/api/students/" + created.id())).body(created);
    }

    // PUT /api/students/18
    @PutMapping("/{id}")
    public StudentResponse update(@PathVariable Integer id, @Valid @RequestBody UpdateStudentRequest request) {
        return studentService.update(id, request);
    }
}
