package ro.catalog;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

// The grade rules, checked through the real HTTP API on the demo data.
// Ana Florea (18) is in 9A, where Matematică (1) is taught by Elena Ionescu (2).
class GradeRulesTest extends IntegrationTest {

    private static final int ANA = 18;
    private static final int MATEMATICA = 1;
    private static final int IONESCU = 2;
    private static final int POPESCU = 1;

    private MvcTestResult postGrade(int teacherId, int score, String type, Integer semester) {
        String body = """
                { "studentId": %d, "subjectId": %d, "teacherId": %d, "score": %d, "type": "%s", "semester": %s }
                """.formatted(ANA, MATEMATICA, teacherId, score, type, semester);
        return mvc.post().uri("/api/grades").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @Test
    @DisplayName("the teacher of the subject in the student's class gives a grade -> 201")
    void validGrade() {
        assertThat(postGrade(IONESCU, 9, "REGULAR", 1))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.semester").isEqualTo(1);
    }

    @Test
    @DisplayName("another teacher -> 400, naming who teaches it")
    void wrongTeacher() {
        assertThat(postGrade(POPESCU, 9, "REGULAR", 1))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.detail").asString().contains("is taught by Elena Ionescu");
    }

    @Test
    @DisplayName("score 11 -> 400, with the wrong field listed")
    void scoreOutOfRange() {
        assertThat(postGrade(IONESCU, 11, "REGULAR", 1))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors.score").isNotNull();
    }

    @Test
    @DisplayName("no semester -> 400")
    void semesterRequired() {
        assertThat(postGrade(IONESCU, 9, "REGULAR", null)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("semester 2 in November -> 400")
    void semesterMustMatchTheDate() {
        assertThat(postGrade(IONESCU, 9, "REGULAR", 2)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("a second exam in the same semester -> 409")
    void oneExamPerSemester() {
        assertThat(postGrade(IONESCU, 8, "EXAM", 1)).hasStatus(HttpStatus.CREATED);
        assertThat(postGrade(IONESCU, 9, "EXAM", 1)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("a re-exam while the school year is open -> 400")
    void noReexamBeforeClosing() {
        assertThat(postGrade(IONESCU, 6, "REEXAM", null)).hasStatus(HttpStatus.BAD_REQUEST);
    }
}
