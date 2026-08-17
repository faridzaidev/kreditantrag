package de.faridzaid.kreditantrag;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** Runs the demo profile as Docker Compose does, including changeset 004. */
@SpringBootTest
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class DemoDataIT {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void demoDataCoversEveryStatus() {
        var statuses = jdbc.queryForList("SELECT DISTINCT status FROM loan_application", String.class);

        assertThat(statuses).containsExactlyInAnyOrder("DRAFT", "SUBMITTED", "IN_REVIEW", "APPROVED", "REJECTED");
    }

    @Test
    void demoDataContainsASubmittedApplicationCreatedByManager() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM loan_application WHERE status = 'SUBMITTED' AND created_by = 'manager'",
                Integer.class);

        assertThat(count).isEqualTo(1);
    }

    @Test
    void historyOfEveryDemoApplicationEndsInItsCurrentStatusAndVersionMatches() {
        Integer inconsistent = jdbc.queryForObject("""
                SELECT count(*) FROM loan_application a
                WHERE a.status <> (SELECT h.to_status FROM status_history h
                                   WHERE h.loan_application_id = a.id ORDER BY h.changed_at DESC LIMIT 1)
                   OR a.version <> (SELECT count(*) - 1 FROM status_history h WHERE h.loan_application_id = a.id)
                """, Integer.class);

        assertThat(inconsistent).isZero();
    }

    @Test
    void newApplicationNumbersContinueAfterTheDemoData() {
        Long next = jdbc.queryForObject("SELECT nextval('loan_application_number_seq')", Long.class);

        assertThat(next).isEqualTo(9);
    }
}
