
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.Test;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PostgreSQLContainerTest {

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:16")
            .withDatabaseName("berber_test_db")
            .withUsername("test_user")
            .withPassword("test_password");

    // Test 1: Container calisiyor mu?

    @Test
    void shouldStartPostgreSQLContainer() {

        assertTrue(postgres.isRunning());
    }

    // Test 2: Veritabanina baglanabiliyor muyuz?

    @Test
    void shouldConnectToPostgreSQL()
            throws Exception {

        try (Connection connection =
                DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword())) {

            assertTrue(connection.isValid(5));
        }
    }

    // Test 3: SQL sorgusu calisiyor mu?

    @Test
    void shouldExecuteSqlQuery()
            throws Exception {

        try (Connection connection =
                DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword());

             Statement statement =
                connection.createStatement();

             ResultSet result =
                statement.executeQuery("SELECT 1")) {

            assertTrue(result.next());

            assertEquals(1, result.getInt(1));
        }
    }

    // Test 4: Dogru veritabanina baglandik mi?

    @Test
    void shouldUseTestDatabase()
            throws Exception {

        try (Connection connection =
                DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword());

             Statement statement =
                connection.createStatement();

             ResultSet result =
                statement.executeQuery(
                    "SELECT current_database()")) {

            assertTrue(result.next());

            assertEquals(
                "berber_test_db",
                result.getString(1));
        }
    }
}
