package ro.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

@SpringBootApplication
@EnableScheduling // runs the @Scheduled school-year job every night
public class BackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendApplication.class, args);
	}

	// "Today" comes from this clock instead of LocalDate.now(), so tests can pin the date.
	// For manual testing, the CATALOG_TODAY env var (e.g. 2027-06-15) makes the whole app run as if it were that day.
	@Bean
	Clock clock(@Value("${CATALOG_TODAY:}") String today) {
		if (today.isBlank()) {
			return Clock.systemDefaultZone();
		}
		ZoneId zone = ZoneId.systemDefault();
		return Clock.fixed(LocalDate.parse(today).atStartOfDay(zone).toInstant(), zone);
	}

}
