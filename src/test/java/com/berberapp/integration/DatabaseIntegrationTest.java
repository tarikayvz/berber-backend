
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.AppointmentRepository;

class DatabaseIntegrationTest
        extends BaseIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    // Test 1
    // Spring Boot context basariyla yuklendi mi?

    @Test
    void shouldLoadSpringContext() {

        assertNotNull(jdbcTemplate);

        assertNotNull(userRepository);

        assertNotNull(employeeRepository);

        assertNotNull(appointmentRepository);
    }

    // Test 2
    // Dogru veritabanina baglandik mi?

    @Test
    void shouldConnectToTestDatabase() {

        String databaseName =
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class);

        assertEquals(
            "berber_test_db",
            databaseName);
    }

    // Test 3
    // SQL sorgulari calisiyor mu?

    @Test
    void shouldExecuteSqlQuery() {

        Integer result =
            jdbcTemplate.queryForObject(
                "SELECT 1",
                Integer.class);

        assertEquals(1, result);
    }

    // Tablo kontrolu icin yardimci metot

    private boolean tableExists(String tableName) {

        Boolean exists =
            jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = ?
                )
                """,
                Boolean.class,
                tableName);

        return Boolean.TRUE.equals(exists);
    }

    // Test 4
    // Users tablosu olusturuldu mu?

    @Test
    void shouldCreateUsersTable() {

        assertTrue(tableExists("users"));
    }

    // Test 5
    // Barber shops tablosu olusturuldu mu?

    @Test
    void shouldCreateBarberShopsTable() {

        assertTrue(tableExists("barber_shops"));
    }

    // Test 6
    // Employees tablosu olusturuldu mu?

    @Test
    void shouldCreateEmployeesTable() {

        assertTrue(tableExists("employees"));
    }

    // Test 7
    // Barber services tablosu olusturuldu mu?

    @Test
    void shouldCreateBarberServicesTable() {

        assertTrue(tableExists("barber_services"));
    }

    // Test 8
    // Appointments tablosu olusturuldu mu?

    @Test
    void shouldCreateAppointmentsTable() {

        assertTrue(tableExists("appointments"));
    }

    // Test 9
    // Calisma saatleri tablosu olusturuldu mu?

    @Test
    void shouldCreateWorkingHoursTable() {

        assertTrue(
            tableExists("employee_working_hours"));
    }

    // Test 10
    // Izin tablosu olusturuldu mu?

    @Test
    void shouldCreateEmployeeLeavesTable() {

        assertTrue(
            tableExists("employee_leaves"));
    }

    // Test 11
    // Calisan hizmet eslestirme tablosu olusturuldu mu?

    @Test
    void shouldCreateEmployeeServiceAssignmentsTable() {

        assertTrue(
            tableExists("employee_service_assignments"));
    }

    // Test 12
    // Berber basvuru tablosu olusturuldu mu?

    @Test
    void shouldCreateBarberApplicationsTable() {

        assertTrue(
            tableExists("barber_applications"));
    }
}
