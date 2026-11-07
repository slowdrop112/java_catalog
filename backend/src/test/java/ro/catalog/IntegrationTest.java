package ro.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Base for tests that start the whole application against the catalog_test database.
// @Transactional: everything a test changes is rolled back when it ends, so tests never affect each other.
@SpringBootTest(classes = {BackendApplication.class, IntegrationTest.TestClock.class})
@AutoConfigureMockMvc // HTTP requests to the controllers without a real server
@ActiveProfiles("test")
@Transactional
public abstract class IntegrationTest {

    // "today" in every test unless the test moves the clock (a Monday in the first semester of 2026-2027)
    protected static final LocalDate TODAY = LocalDate.of(2026, 11, 9);

    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.setDate(TODAY);
    }

    @TestConfiguration
    static class TestClock {

        @Bean
        @Primary // used instead of the real clock everywhere a Clock is injected
        MutableClock mutableClock() {
            return new MutableClock(TODAY);
        }
    }
}
