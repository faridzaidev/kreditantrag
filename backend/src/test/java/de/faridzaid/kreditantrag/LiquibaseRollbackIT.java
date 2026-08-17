package de.faridzaid.kreditantrag;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import javax.sql.DataSource;
import liquibase.command.CommandScope;
import liquibase.command.core.helpers.DbUrlConnectionArgumentsCommandStep;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

/** Rolls back all four changesets and applies them again, so every rollback is known to work. */
@SpringBootTest
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
@DirtiesContext
class LiquibaseRollbackIT {

    static final String CHANGELOG = "db/changelog/db.changelog-master.yaml";

    @Autowired
    DataSource dataSource;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void allChangesetsCanBeRolledBackAndReapplied() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(connection));

            new CommandScope("rollbackCount")
                    .addArgumentValue(DbUrlConnectionArgumentsCommandStep.DATABASE_ARG, database)
                    .addArgumentValue("changelogFile", CHANGELOG)
                    .addArgumentValue("contexts", "schema,demo")
                    .addArgumentValue("count", 4)
                    .execute();
            assertThat(tableCount()).isZero();

            new CommandScope("update")
                    .addArgumentValue(DbUrlConnectionArgumentsCommandStep.DATABASE_ARG, database)
                    .addArgumentValue("changelogFile", CHANGELOG)
                    .addArgumentValue("contexts", "schema,demo")
                    .execute();
            assertThat(tableCount()).isEqualTo(2);
        }
    }

    private Integer tableCount() {
        return jdbc.queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_name IN ('loan_application', 'status_history')
                """, Integer.class);
    }
}
