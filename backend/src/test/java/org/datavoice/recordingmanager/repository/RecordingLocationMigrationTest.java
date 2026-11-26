package org.datavoice.recordingmanager.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies the recording-location integrity migration against PostgreSQL.
 *
 * @author Brandon N
 */
@Testcontainers(disabledWithoutDocker = true)
class RecordingLocationMigrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("recording_manager")
            .withUsername("test")
            .withPassword("test");

    /**
     * Verifies migration deduplication and the uniqueness constraint for future location rows.
     *
     * @throws SQLException if a database operation fails
     */
    @Test
    void migrationDeduplicatesExistingRowsAndPreventsFutureDuplicates() throws SQLException {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("1"))
                .load()
                .migrate();

        long recordingId;
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            try (ResultSet result = statement.executeQuery("""
                    INSERT INTO recordings (session_id, agent_id, caller, callee, status)
                    VALUES ('migration-test', 'agent-42', 'caller', 'callee', 'INCOMPLETE')
                    RETURNING id
                    """)) {
                result.next();
                recordingId = result.getLong(1);
            }
            insertLocation(statement, recordingId);
            insertLocation(statement, recordingId);
        }

        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            try (ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM recording_locations")) {
                result.next();
                assertEquals(1, result.getInt(1));
            }
            assertThrows(SQLException.class, () -> insertLocation(statement, recordingId));
        }
    }

    /**
     * Opens a JDBC connection to the PostgreSQL test container.
     *
     * @return an open database connection
     * @throws SQLException if the connection cannot be opened
     */
    private static Connection connection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    /**
     * Inserts a location row with fixed test coordinates and event details.
     *
     * @param statement statement used to execute the insert
     * @param recordingId recording identifier to associate with the row
     * @throws SQLException if the insert fails
     */
    private static void insertLocation(Statement statement, long recordingId) throws SQLException {
        statement.executeUpdate("""
                INSERT INTO recording_locations (recording_id, latitude, longitude, event_timestamp, event_type)
                VALUES (%d, -33.934, 18.861, '2026-11-13T08:21:32Z', 'START')
                """.formatted(recordingId));
    }
}