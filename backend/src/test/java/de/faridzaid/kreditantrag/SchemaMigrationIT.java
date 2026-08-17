package de.faridzaid.kreditantrag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Starting the context at all proves that Hibernate accepted the schema (ddl-auto=validate).
 * The assertions make sure the schema really came from Liquibase.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SchemaMigrationIT {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void liquibaseAppliesAllSchemaChangesets() {
        var ids = jdbc.queryForList("SELECT id FROM databasechangelog ORDER BY orderexecuted", String.class);

        assertThat(ids).containsExactly(
                "001-create-loan-application",
                "002-create-status-history",
                "003-add-indexes");
    }

    @Test
    void databaseRejectsAmountOutsideTheAllowedRange() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO loan_application (id, application_number, applicant_name, amount, term_months,
                    purpose, status, created_by, created_at, updated_at, version)
                VALUES (gen_random_uuid(), 'KA-2026-000001', 'Test Person', 999.99, 12,
                    'OTHER', 'DRAFT', 'clerk', now(), now(), 0)
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_loan_application_amount");
    }
}
