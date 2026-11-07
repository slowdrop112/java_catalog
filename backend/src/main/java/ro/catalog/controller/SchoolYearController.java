package ro.catalog.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.catalog.dto.SchoolYearResponse;
import ro.catalog.service.SchoolYearService;

import java.util.List;

// Read only: school years and their dates are set by developers through Flyway migrations
@RestController
@RequestMapping("/api/school-years")
public class SchoolYearController {

    private final SchoolYearService schoolYearService;

    public SchoolYearController(SchoolYearService schoolYearService) {
        this.schoolYearService = schoolYearService;
    }

    // GET /api/school-years -> newest first
    @GetMapping
    public List<SchoolYearResponse> findAll() {
        return schoolYearService.findAll().stream().map(SchoolYearResponse::from).toList();
    }

    // GET /api/school-years/current
    @GetMapping("/current")
    public SchoolYearResponse current() {
        return SchoolYearResponse.from(schoolYearService.current());
    }

    // GET /api/school-years/2026
    @GetMapping("/{startYear}")
    public SchoolYearResponse findById(@PathVariable Integer startYear) {
        return SchoolYearResponse.from(schoolYearService.get(startYear));
    }
}
