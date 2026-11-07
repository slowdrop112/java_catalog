package ro.catalog;

import org.junit.jupiter.api.Test;

// The whole application starts: Flyway migrates catalog_test and Hibernate validates every entity against it.
// It extends IntegrationTest for the fixed clock: with the real clock, the startup job could close or finalize
// the demo school years in catalog_test once the real date passes them.
class BackendApplicationTests extends IntegrationTest {

	@Test
	void contextLoads() {
	}

}
