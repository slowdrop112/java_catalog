package ro.catalog.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ro.catalog.dto.RankingEntry;
import ro.catalog.dto.StudentAveragesResponse;
import ro.catalog.service.AverageService;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AverageController {

    private final AverageService averageService;

    public AverageController(AverageService averageService) {
        this.averageService = averageService;
    }

    // GET /api/students/9/averages                 -> this school year
    // GET /api/students/9/averages?schoolYear=2025 -> another school year
    @GetMapping("/students/{studentId}/averages")
    public StudentAveragesResponse forStudent(@PathVariable Integer studentId,
                                              @RequestParam(required = false) Integer schoolYear) {
        return averageService.forStudent(studentId, schoolYear);
    }

    // GET /api/classes/1/catalog[?schoolYear=2025] -> every student of the class that year, with every subject
    @GetMapping("/classes/{classId}/catalog")
    public List<StudentAveragesResponse> catalog(@PathVariable Integer classId,
                                                 @RequestParam(required = false) Integer schoolYear) {
        return averageService.forClass(classId, schoolYear);
    }

    // GET /api/classes/1/ranking[?schoolYear=2025] -> by general average
    @GetMapping("/classes/{classId}/ranking")
    public List<RankingEntry> ranking(@PathVariable Integer classId,
                                      @RequestParam(required = false) Integer schoolYear) {
        return averageService.ranking(classId, schoolYear);
    }
}
