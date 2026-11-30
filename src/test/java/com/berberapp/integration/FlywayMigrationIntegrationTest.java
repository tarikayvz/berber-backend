
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.flywaydb.core.Flyway;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class FlywayMigrationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Flyway flyway;

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private long count(String sql) {

        Long result = jdbcTemplate.queryForObject(
                sql,
                Long.class);

        assertNotNull(result);

        return result;
    }

    // ==========================================
    // 1. FLYWAY VALIDATION
    // ==========================================

    @Test
    void shouldValidateFlywayMigrations() {

        assertDoesNotThrow(() -> flyway.validate());
    }

    // ==========================================
    // 2. CURRENT SCHEMA VERSION
    // ==========================================

    @Test
    void shouldHaveCurrentSchemaVersionFour() {

        assertNotNull(flyway.info().current());

        assertEquals(
                "4",
                flyway.info()
                    .current()
                    .getVersion()
                    .getVersion());
    }

    // ==========================================
    // 3. MIGRATION HISTORY
    // ==========================================

    @Test
    void shouldHaveSuccessfullyAppliedAllFourMigrations() {

        List<String> versions =
                jdbcTemplate.queryForList(
                    """
                    SELECT version
                    FROM public.flyway_schema_history
                    WHERE success = true
                      AND type = 'SQL'
                    ORDER BY installed_rank
                    """,
                    String.class);

        assertEquals(
                List.of("1", "2", "3", "4"),
                versions);
    }

    // ==========================================
    // 4. NO FAILED MIGRATIONS
    // ==========================================

    @Test
    void shouldNotHaveFailedMigrations() {

        assertEquals(
                0L,
                count("""
                    SELECT COUNT(*)
                    FROM public.flyway_schema_history
                    WHERE success = false
                    """));
    }

    // ==========================================
    // 5. NO BASELINE ON FRESH DATABASE
    // ==========================================

    @Test
    void shouldNotHaveBaselineMigration() {

        assertEquals(
                0L,
                count("""
                    SELECT COUNT(*)
                    FROM public.flyway_schema_history
                    WHERE type = 'BASELINE'
                    """));
    }

    // ==========================================
    // 6. APPLICATION TABLES
    // ==========================================

    @Test
    void shouldHaveAllApplicationTables() {

        List<String> tables =
                jdbcTemplate.queryForList(
                    """
                    SELECT table_name
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                      AND table_type = 'BASE TABLE'
                      AND table_name <> 'flyway_schema_history'
                    ORDER BY table_name
                    """,
                    String.class);

        assertEquals(
                List.of(
                    "appointments",
                    "audit_logs",
                    "barber_applications",
                    "barber_services",
                    "barber_shops",
                    "employee_leave_requests",
                    "employee_leaves",
                    "employee_service_assignments",
                    "employee_working_hours",
                    "employees",
                    "notifications",
                    "refresh_tokens",
                    "users"
                ),
                tables);
    }

    // ==========================================
    // 7. PRIMARY KEYS
    // ==========================================

    @Test
    void shouldHaveThirteenApplicationPrimaryKeys() {

        assertEquals(
                13L,
                count("""
                    SELECT COUNT(*)
                    FROM information_schema.table_constraints
                    WHERE table_schema = 'public'
                      AND constraint_type = 'PRIMARY KEY'
                      AND table_name <> 'flyway_schema_history'
                    """));
    }

    // ==========================================
    // 8. FOREIGN KEYS
    // ==========================================

    @Test
    void shouldHaveNineteenForeignKeys() {

        assertEquals(
                19L,
                count("""
                    SELECT COUNT(*)
                    FROM information_schema.table_constraints
                    WHERE table_schema = 'public'
                      AND constraint_type = 'FOREIGN KEY'
                      AND table_name <> 'flyway_schema_history'
                    """));
    }

    // ==========================================
    // 9. UNIQUE CONSTRAINTS
    // ==========================================

    @Test
    void shouldHaveEightUniqueConstraints() {

        assertEquals(
                8L,
                count("""
                    SELECT COUNT(*)
                    FROM information_schema.table_constraints
                    WHERE table_schema = 'public'
                      AND constraint_type = 'UNIQUE'
                      AND table_name <> 'flyway_schema_history'
                    """));
    }

    // ==========================================
    // 10. CHECK CONSTRAINTS
    // ==========================================

    @Test
    void shouldHaveTwentyOneCheckConstraints() {

        assertEquals(
                21L,
                count("""
                    SELECT COUNT(*)
                    FROM pg_constraint c
                    JOIN pg_class t
                        ON t.oid = c.conrelid
                    JOIN pg_namespace n
                        ON n.oid = t.relnamespace
                    WHERE n.nspname = 'public'
                      AND c.contype = 'c'
                      AND t.relname <> 'flyway_schema_history'
                    """));
    }

    // ==========================================
    // 11. APPLICATION INDEXES
    // ==========================================

    @Test
    void shouldHaveFortyApplicationIndexes() {

        assertEquals(
                40L,
                count("""
                    SELECT COUNT(*)
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                      AND tablename <> 'flyway_schema_history'
                    """));
    }

    // ==========================================
    // 12. VALID INDEXES
    // ==========================================

    @Test
    void shouldNotHaveInvalidApplicationIndexes() {

        assertEquals(
                0L,
                count("""
                    SELECT COUNT(*)
                    FROM pg_index i
                    JOIN pg_class t
                        ON t.oid = i.indrelid
                    JOIN pg_namespace n
                        ON n.oid = t.relnamespace
                    WHERE n.nspname = 'public'
                      AND t.relname <> 'flyway_schema_history'
                      AND (
                          i.indisvalid = false
                          OR i.indisready = false
                      )
                    """));
    }

    // ==========================================
    // 13. IDENTITY COLUMNS
    // ==========================================

    @Test
    void shouldHaveThirteenIdentityColumns() {

        assertEquals(
                13L,
                count("""
                    SELECT COUNT(*)
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name <> 'flyway_schema_history'
                      AND is_identity = 'YES'
                      AND identity_generation = 'BY DEFAULT'
                    """));
    }

    // ==========================================
    // 14. PASSWORD NOT NULL
    // ==========================================

    @Test
    void shouldRequireUserPassword() {

        String nullable =
                jdbcTemplate.queryForObject(
                    """
                    SELECT is_nullable
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name = 'users'
                      AND column_name = 'password'
                    """,
                    String.class);

        assertEquals("NO", nullable);
    }

    // ==========================================
    // 15. ROLE NOT NULL
    // ==========================================

    @Test
    void shouldRequireUserRole() {

        String nullable =
                jdbcTemplate.queryForObject(
                    """
                    SELECT is_nullable
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name = 'users'
                      AND column_name = 'role'
                    """,
                    String.class);

        assertEquals("NO", nullable);
    }

    // ==========================================
    // 16. NOTIFICATION CONSISTENCY
    // ==========================================

    @Test
    void shouldHaveValidatedNotificationConsistencyConstraint() {

        assertEquals(
                1L,
                count("""
                    SELECT COUNT(*)
                    FROM pg_constraint
                    WHERE conrelid =
                        'public.notifications'::regclass
                      AND conname =
                        'chk_notification_consistency'
                      AND contype = 'c'
                      AND convalidated = true
                    """));
    }

    // ==========================================
    // 17. NO PENDING MIGRATIONS
    // ==========================================

    @Test
    void shouldNotHavePendingMigrations() {

        assertEquals(
                0,
                flyway.info().pending().length);
    }

    // ==========================================
    // 18. MIGRATION IDEMPOTENCY
    // ==========================================

    @Test
    void shouldNotReapplyExecutedMigrations() {

        long before = count("""
                SELECT COUNT(*)
                FROM public.flyway_schema_history
                """);

        var result = flyway.migrate();

        assertEquals(
                0,
                result.migrationsExecuted);

        long after = count("""
                SELECT COUNT(*)
                FROM public.flyway_schema_history
                """);

        assertEquals(before, after);
    }
    @Test
    void shouldHaveAuditColumns() {
        assertEquals(List.of("action", "actor_role", "actor_user_id", "created_at",
                "id", "outcome", "reason_code", "request_id", "target_id", "target_type"),
            jdbcTemplate.queryForList("SELECT column_name FROM information_schema.columns WHERE table_schema='public' AND table_name='audit_logs' ORDER BY column_name", String.class));
    }

    @Test
    void shouldHaveAuditIndexes() {
        assertEquals(List.of("audit_logs_pkey", "idx_audit_logs_action", "idx_audit_logs_actor",
                "idx_audit_logs_created_at", "idx_audit_logs_request"),
            jdbcTemplate.queryForList("SELECT indexname FROM pg_indexes WHERE schemaname='public' AND tablename='audit_logs' ORDER BY indexname", String.class));
    }
}
