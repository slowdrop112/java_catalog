package ro.catalog.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ro.catalog.model.SchoolYear;
import ro.catalog.repository.SchoolYearRepository;

import java.time.LocalDate;

// Every night (and once at startup, in case the server was off on the day) closes and finalizes the school
// years that are due. The loop lives here, apart from SchoolYearClosingService, on purpose: Spring's
// @Transactional only works when a method is called from another bean, so each close() and finalizeYear()
// call below runs in its own transaction.
@Component
public class SchoolYearJob {

    private static final Logger log = LoggerFactory.getLogger(SchoolYearJob.class);

    private final SchoolYearRepository schoolYears;
    private final SchoolYearClosingService closingService;
    private final SchoolYearService schoolYearService;

    public SchoolYearJob(SchoolYearRepository schoolYears, SchoolYearClosingService closingService,
                         SchoolYearService schoolYearService) {
        this.schoolYears = schoolYears;
        this.closingService = closingService;
        this.schoolYearService = schoolYearService;
    }

    @Scheduled(cron = "0 5 0 * * *") // every day at 00:05
    @EventListener(ApplicationReadyEvent.class)
    public void run() {
        LocalDate today = schoolYearService.today();
        for (SchoolYear year : schoolYears.findByFinalizedAtIsNullOrderByStartYear()) {
            boolean closed = year.isClosed();
            if (!closed && !today.isBefore(year.getClosingDate())) {
                closingService.close(year.getStartYear());
                closed = true;
                log.info("School year {} closed", year.getStartYear());
            }
            // both can happen in one run, e.g. if the server was off from June until September
            if (closed && today.isAfter(year.getEndDate())) {
                try {
                    closingService.finalizeYear(year.getStartYear());
                    log.info("School year {} finalized", year.getStartYear());
                } catch (IllegalStateException e) {
                    log.warn("{} - will retry tomorrow", e.getMessage());
                }
            }
        }
    }
}
