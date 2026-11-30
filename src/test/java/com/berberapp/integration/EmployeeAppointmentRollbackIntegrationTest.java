package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.AppointmentStatusService;
import com.berberapp.service.NotificationService;

class EmployeeAppointmentRollbackIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final String PASSWORD =
        "GucluSifre123!";

    private static final String FAILURE_MESSAGE =
        "Simulated notification failure";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentStatusService appointmentStatusService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private NotificationService notificationService;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User customer;

    private User employeeAccount;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private AuthenticatedUserPrincipal principal;

    private LocalDateTime now;

    // ==========================================
    // TEST EXCEPTION
    // ==========================================

    private static class SimulatedNotificationException
            extends RuntimeException {

        private static final long serialVersionUID = 1L;

        SimulatedNotificationException() {

            super(FAILURE_MESSAGE);
        }
    }

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        now = LocalDateTime.now(ZONE_ID);

        transactionTemplate.executeWithoutResult(status -> {

            owner = createUser("BARBER_OWNER");

            customer = createUser("CUSTOMER");

            employeeAccount = createUser("EMPLOYEE");

            shop = createShop();

            employee = createEmployee();

            service = createService();
        });

        principal = new AuthenticatedUserPrincipal(

            employeeAccount.getId(),

            employeeAccount.getEmail(),

            employeeAccount.getRole(),

            employeeAccount.getTokenVersion()
        );
    }

    // ==========================================
    // CREATE USER
    // ==========================================

    private User createUser(String role) {

        User user = new User();

        user.setName("Rollback Test User");

        user.setEmail(
            UUID.randomUUID() + "@test.com");

        user.setPassword(
            passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Rollback Test Barber");

        barberShop.setCity("Gumushane");

        barberShop.setDistrict("Kelkit");

        barberShop.setAddress("Test Adres");

        barberShop.setPhone("05551234567");

        barberShop.setOwner(owner);

        return barberShopRepository
            .saveAndFlush(barberShop);
    }

    // ==========================================
    // CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee() {

        Employee newEmployee = new Employee();

        newEmployee.setName("Rollback Test Employee");

        newEmployee.setPhone("05554443322");

        newEmployee.setSpecialization("Sac Kesimi");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(shop);

        newEmployee.setUser(employeeAccount);

        return employeeRepository
            .saveAndFlush(newEmployee);
    }

    // ==========================================
    // CREATE SERVICE
    // ==========================================

    private BarberService createService() {

        BarberService barberService =
            new BarberService();

        barberService.setName("Sac Kesimi");

        barberService.setDescription("Test Hizmeti");

        barberService.setPrice(
            new BigDecimal("300.00"));

        barberService.setDurationMinutes(30);

        barberService.setActive(true);

        barberService.setBarberShop(shop);

        return barberServiceRepository
            .saveAndFlush(barberService);
    }

    // ==========================================
    // CREATE APPOINTMENT
    // ==========================================

    private Long createAppointment(

            AppointmentStatus appointmentStatus,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime) {

        return transactionTemplate.execute(status -> {

            Appointment appointment =
                new Appointment();

            appointment.setCustomer(

                userRepository.getReferenceById(
                    customer.getId()));

            appointment.setEmployee(

                employeeRepository.getReferenceById(
                    employee.getId()));

            appointment.setBarberShop(

                barberShopRepository.getReferenceById(
                    shop.getId()));

            appointment.setService(

                barberServiceRepository.getReferenceById(
                    service.getId()));

            appointment.setServiceName("Sac Kesimi");

            appointment.setTotalPrice(
                new BigDecimal("300.00"));

            appointment.setDurationMinutes(30);

            appointment.setStartDateTime(
                startDateTime);

            appointment.setEndDateTime(
                endDateTime);

            appointment.setStatus(
                appointmentStatus);

            appointment.setCustomerNote(
                "Rollback integration test");

            return appointmentRepository

                .saveAndFlush(appointment)

                .getId();
        });
    }

    // ==========================================
    // CURRENT APPOINTMENT
    // ==========================================

    private Long createCurrentAppointment(
            AppointmentStatus status) {

        return createAppointment(

            status,

            now.minusMinutes(10),

            now.plusMinutes(20));
    }

    // ==========================================
    // EXPIRED APPOINTMENT
    // ==========================================

    private Long createExpiredAppointment(
            AppointmentStatus status) {

        return createAppointment(

            status,

            now.minusHours(2),

            now.minusMinutes(90));
    }

    // ==========================================
    // READ APPOINTMENT STATUS FROM DATABASE
    // ==========================================

    private AppointmentStatus readAppointmentStatus(
            Long appointmentId) {

        String status = jdbcTemplate.queryForObject(

            """
            SELECT status
            FROM appointments
            WHERE id = ?
            """,

            String.class,

            appointmentId);

        assertNotNull(status);

        return AppointmentStatus.valueOf(status);
    }

    // ==========================================
    // ASSERT APPOINTMENT STATUS
    // ==========================================

    private void assertAppointmentStatus(

            Long appointmentId,

            AppointmentStatus expectedStatus) {

        assertEquals(

            expectedStatus,

            readAppointmentStatus(appointmentId));
    }

    // ==========================================
    // READ UPDATED AT
    // ==========================================

    private LocalDateTime readUpdatedAt(
            Long appointmentId) {

        return jdbcTemplate.queryForObject(

            """
            SELECT updated_at
            FROM appointments
            WHERE id = ?
            """,

            LocalDateTime.class,

            appointmentId);
    }

    // ==========================================
    // NOTIFICATION COUNT
    // ==========================================

    private long countNotifications(

            Long appointmentId,

            NotificationType notificationType) {

        String deduplicationKey =

            "APPOINTMENT:"

            + appointmentId

            + ":"

            + notificationType.name()

            + ":USER:"

            + customer.getId();

        Long count = jdbcTemplate.queryForObject(

            """
            SELECT COUNT(*)
            FROM notifications
            WHERE deduplication_key = ?
            """,

            Long.class,

            deduplicationKey);

        return count == null ? 0L : count;
    }

    // ==========================================
    // ASSERT NOTIFICATION COUNT
    // ==========================================

    private void assertNotificationCount(

            Long appointmentId,

            NotificationType notificationType,

            long expectedCount) {

        assertEquals(

            expectedCount,

            countNotifications(

                appointmentId,

                notificationType));
    }

    // ==========================================
    // SIMULATE FAILURE BEFORE INSERT
    // ==========================================

    private void failBeforeNotificationInsert(

            Long appointmentId,

            NotificationType notificationType,

            AppointmentStatus expectedTemporaryStatus) {

        doAnswer(invocation -> {

            // Randevu gercekten guncellendi mi?

            assertAppointmentStatus(

                appointmentId,

                expectedTemporaryStatus);

            // Bildirim henuz kaydedilmedi.

            assertNotificationCount(

                appointmentId,

                notificationType,

                0L);

            throw new SimulatedNotificationException();

        }).when(notificationService)

            .createNotification(

                eq(customer.getId()),

                eq(notificationType),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(appointmentId));
    }

    // ==========================================
    // SIMULATE FAILURE AFTER REAL INSERT
    // ==========================================

    private void failAfterNotificationInsert(

            Long appointmentId,

            NotificationType notificationType,

            AppointmentStatus expectedTemporaryStatus) {

        doAnswer(invocation -> {

            // Gercek NotificationService metodunu
            // calistir ve SQL INSERT islemini yap.

            Object result = invocation.callRealMethod();

            assertEquals(Boolean.TRUE, result);

            // Ayni transaction icinde randevunun
            // yeni durumunu dogrula.

            assertAppointmentStatus(

                appointmentId,

                expectedTemporaryStatus);

            // Bildirimin gercekten kaydedildigini
            // SQL sorgusuyla dogrula.

            assertNotificationCount(

                appointmentId,

                notificationType,

                1L);

            // INSERT sonrasinda hata olustur.

            throw new SimulatedNotificationException();

        }).when(notificationService)

            .createNotification(

                eq(customer.getId()),

                eq(notificationType),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(appointmentId));
    }

    // ==========================================
    // ASSERT EXPECTED FAILURE
    // ==========================================

    private void assertNotificationFailure(
            Runnable operation) {

        SimulatedNotificationException exception =

            assertThrows(

                SimulatedNotificationException.class,

                operation::run);

        assertEquals(

            FAILURE_MESSAGE,

            exception.getMessage());
    }

    // ==========================================
    // ASSERT ROLLBACK
    // ==========================================

    private void assertRollback(

            Long appointmentId,

            AppointmentStatus originalStatus,

            NotificationType notificationType) {

        assertAppointmentStatus(

            appointmentId,

            originalStatus);

        assertNotificationCount(

            appointmentId,

            notificationType,

            0L);
    }

    // ==========================================
    // TEST 1
    // START ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackStartWhenNotificationFails() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        failBeforeNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_STARTED,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationFailure(() ->

            appointmentStatusService.startByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.CONFIRMED,

            NotificationType.APPOINTMENT_STARTED);
    }

    // ==========================================
    // TEST 2
    // COMPLETE ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackCompleteWhenNotificationFails() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        failBeforeNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_COMPLETED,

            AppointmentStatus.COMPLETED);

        assertNotificationFailure(() ->

            appointmentStatusService.completeByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.IN_PROGRESS,

            NotificationType.APPOINTMENT_COMPLETED);
    }

    // ==========================================
    // TEST 3
    // NO_SHOW ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackNoShowWhenNotificationFails() {

        Long appointmentId =

            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        failBeforeNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_NO_SHOW,

            AppointmentStatus.NO_SHOW);

        assertNotificationFailure(() ->

            appointmentStatusService.markNoShowByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.CONFIRMED,

            NotificationType.APPOINTMENT_NO_SHOW);
    }

    // ==========================================
    // TEST 4
    // UPDATED_AT ROLLBACK
    // ==========================================

    @Test
    void shouldPreserveUpdatedAtAfterRollback() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        // Eski ve yeni timestamp arasindaki farki
        // deterministik olarak olustur.

        LocalDateTime oldTimestamp =

            now.minusDays(1).withNano(0);

        jdbcTemplate.update(

            """
            UPDATE appointments
            SET updated_at = ?
            WHERE id = ?
            """,

            oldTimestamp,

            appointmentId);

        LocalDateTime originalUpdatedAt =

            readUpdatedAt(appointmentId);

        assertNotNull(originalUpdatedAt);

        doAnswer(invocation -> {

            assertAppointmentStatus(

                appointmentId,

                AppointmentStatus.IN_PROGRESS);

            LocalDateTime temporaryUpdatedAt =

                readUpdatedAt(appointmentId);

            assertNotNull(temporaryUpdatedAt);

            assertTrue(

                temporaryUpdatedAt.isAfter(
                    originalUpdatedAt));

            throw new SimulatedNotificationException();

        }).when(notificationService)

            .createNotification(

                eq(customer.getId()),

                eq(NotificationType.APPOINTMENT_STARTED),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(appointmentId));

        assertNotificationFailure(() ->

            appointmentStatusService.startByEmployee(

                appointmentId,

                principal));

        assertEquals(

            originalUpdatedAt,

            readUpdatedAt(appointmentId));

        assertRollback(

            appointmentId,

            AppointmentStatus.CONFIRMED,

            NotificationType.APPOINTMENT_STARTED);
    }

    // ==========================================
    // TEST 5
    // ROLLBACK AFTER REAL NOTIFICATION INSERT
    // ==========================================

    @Test
    void shouldRollbackAppointmentAndInsertedNotification() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        failAfterNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_COMPLETED,

            AppointmentStatus.COMPLETED);

        assertNotificationFailure(() ->

            appointmentStatusService.completeByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.IN_PROGRESS,

            NotificationType.APPOINTMENT_COMPLETED);
    }

    // ==========================================
    // TEST 6
    // RETRY START AFTER ROLLBACK
    // ==========================================

    @Test
    void shouldAllowStartRetryAfterRollback() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        failAfterNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_STARTED,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationFailure(() ->

            appointmentStatusService.startByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.CONFIRMED,

            NotificationType.APPOINTMENT_STARTED);

        // Simule edilen hatayi kaldir.

        reset(notificationService);

        appointmentStatusService.startByEmployee(

            appointmentId,

            principal);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(

            appointmentId,

            NotificationType.APPOINTMENT_STARTED,

            1L);
    }

    // ==========================================
    // TEST 7
    // RETRY COMPLETE AFTER ROLLBACK
    // ==========================================

    @Test
    void shouldAllowCompleteRetryAfterRollback() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        failAfterNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_COMPLETED,

            AppointmentStatus.COMPLETED);

        assertNotificationFailure(() ->

            appointmentStatusService.completeByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.IN_PROGRESS,

            NotificationType.APPOINTMENT_COMPLETED);

        reset(notificationService);

        appointmentStatusService.completeByEmployee(

            appointmentId,

            principal);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.COMPLETED);

        assertNotificationCount(

            appointmentId,

            NotificationType.APPOINTMENT_COMPLETED,

            1L);
    }

    // ==========================================
    // TEST 8
    // RETRY NO_SHOW AFTER ROLLBACK
    // ==========================================

    @Test
    void shouldAllowNoShowRetryAfterRollback() {

        Long appointmentId =

            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        failAfterNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_NO_SHOW,

            AppointmentStatus.NO_SHOW);

        assertNotificationFailure(() ->

            appointmentStatusService.markNoShowByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.CONFIRMED,

            NotificationType.APPOINTMENT_NO_SHOW);

        reset(notificationService);

        appointmentStatusService.markNoShowByEmployee(

            appointmentId,

            principal);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.NO_SHOW);

        assertNotificationCount(

            appointmentId,

            NotificationType.APPOINTMENT_NO_SHOW,

            1L);
    }

    // ==========================================
    // TEST 9
    // DATABASE LOCK RELEASE AFTER ROLLBACK
    // ==========================================

    @Test
    void shouldReleaseDatabaseLocksAfterRollback() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        failAfterNotificationInsert(

            appointmentId,

            NotificationType.APPOINTMENT_STARTED,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationFailure(() ->

            appointmentStatusService.startByEmployee(

                appointmentId,

                principal));

        assertRollback(

            appointmentId,

            AppointmentStatus.CONFIRMED,

            NotificationType.APPOINTMENT_STARTED);

        // Yeni ve bagimsiz transaction ac.
        // NOWAIT sayesinde kilit kalmissa
        // beklemeden PostgreSQL hatasi alinir.

        assertDoesNotThrow(() ->

            transactionTemplate.executeWithoutResult(status -> {

                Long lockedEmployeeId =

                    jdbcTemplate.queryForObject(

                        """
                        SELECT id
                        FROM employees
                        WHERE id = ?
                        FOR UPDATE NOWAIT
                        """,

                        Long.class,

                        employee.getId());

                assertEquals(

                    employee.getId(),

                    lockedEmployeeId);

                Long lockedUserId =

                    jdbcTemplate.queryForObject(

                        """
                        SELECT id
                        FROM users
                        WHERE id = ?
                        FOR UPDATE NOWAIT
                        """,

                        Long.class,

                        employeeAccount.getId());

                assertEquals(

                    employeeAccount.getId(),

                    lockedUserId);

                Long lockedAppointmentId =

                    jdbcTemplate.queryForObject(

                        """
                        SELECT id
                        FROM appointments
                        WHERE id = ?
                        FOR UPDATE NOWAIT
                        """,

                        Long.class,

                        appointmentId);

                assertEquals(

                    appointmentId,

                    lockedAppointmentId);
            }));
    }

    // ==========================================
    // TEST 10
    // SUCCESSFUL TRANSACTION COMMIT
    // ==========================================

    @Test
    void shouldCommitAppointmentAndNotificationTogether() {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        appointmentStatusService.startByEmployee(

            appointmentId,

            principal);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(

            appointmentId,

            NotificationType.APPOINTMENT_STARTED,

            1L);

        appointmentStatusService.completeByEmployee(

            appointmentId,

            principal);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.COMPLETED);

        assertNotificationCount(

            appointmentId,

            NotificationType.APPOINTMENT_STARTED,

            1L);

        assertNotificationCount(

            appointmentId,

            NotificationType.APPOINTMENT_COMPLETED,

            1L);
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @AfterEach
    void tearDown() {

        reset(notificationService);

        if (shop == null || shop.getId() == null) {

            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            // 1. Bildirimleri sil.

            for (User user :

                    List.of(

                        owner,

                        customer,

                        employeeAccount)) {

                jdbcTemplate.update(

                    """
                    DELETE FROM notifications
                    WHERE recipient_id = ?
                    """,

                    user.getId());
            }

            // 2. Randevulari sil.

            appointmentRepository.deleteAll(

                appointmentRepository

                    .findByBarberShopIdOrderByStartDateTimeAsc(

                        shop.getId()));

            appointmentRepository.flush();

            // 3. Calisani sil.

            employeeRepository.deleteById(

                employee.getId());

            employeeRepository.flush();

            // 4. Hizmeti sil.

            barberServiceRepository.deleteById(

                service.getId());

            barberServiceRepository.flush();

            // 5. Isletmeyi sil.

            barberShopRepository.deleteById(

                shop.getId());

            barberShopRepository.flush();

            // 6. Kullanicilari sil.

            userRepository.deleteAllById(

                List.of(

                    owner.getId(),

                    customer.getId(),

                    employeeAccount.getId()));

            userRepository.flush();
        });
    }
}