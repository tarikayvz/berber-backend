package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.config.AppointmentAutomationProperties;

import com.berberapp.dto.AppointmentAutomationResult;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.AppointmentAutomationService;
import com.berberapp.service.AppointmentAutomationTransactionService;

class AppointmentAutomationIntegrationTest
        extends BaseIntegrationTest {

    private static final LocalDateTime NOW =
            LocalDateTime.of(
                    2030, 1, 15, 14, 0);

    @Autowired
    private AppointmentAutomationService
            automationService;

    @Autowired
    private AppointmentAutomationTransactionService
            transactionService;

    @Autowired
    private AppointmentAutomationProperties
            properties;

    @Autowired
    private AppointmentRepository
            appointmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository
            barberShopRepository;

    @Autowired
    private EmployeeRepository
            employeeRepository;

    @Autowired
    private BarberServiceRepository
            barberServiceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager
            transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TransactionTemplate transactionTemplate;

    private User owner;

    private User customer;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private int originalBatchSize;

    private final List<Long> appointmentIds =
            new ArrayList<>();

    // ==========================================
    // TEST FIXTURE
    // ==========================================

    @BeforeEach
    void setUp() {

        transactionTemplate =
                new TransactionTemplate(
                        transactionManager);

        originalBatchSize =
                properties.getBatchSize();

        appointmentIds.clear();

        transactionTemplate.executeWithoutResult(
                transactionStatus -> {

            owner = createUser(
                    "Automation Owner",
                    "BARBER_OWNER");

            customer = createUser(
                    "Automation Customer",
                    "CUSTOMER");

            shop = new BarberShop();

            shop.setName("Automation Test Barber");
            shop.setCity("Samsun");
            shop.setDistrict("Atakum");
            shop.setAddress("Test Mahallesi No 10");
            shop.setPhone("05551234567");
            shop.setDescription("Automation test shop");
            shop.setOwner(owner);

            shop = barberShopRepository
                    .saveAndFlush(shop);

            employee = new Employee();

            employee.setName("Mehmet Yilmaz");
            employee.setPhone("05559876543");
            employee.setSpecialization("Sac kesimi");
            employee.setDescription("Test employee");
            employee.setActive(true);
            employee.setBarberShop(shop);

            employee = employeeRepository
                    .saveAndFlush(employee);

            service = new BarberService();

            service.setName("Sac Kesimi");
            service.setDescription("Test service");
            service.setPrice(new BigDecimal("300.00"));
            service.setDurationMinutes(30);
            service.setActive(true);
            service.setBarberShop(shop);

            service = barberServiceRepository
                    .saveAndFlush(service);
        });
    }

    // ==========================================
    // TEST CLEANUP
    // ==========================================

    @AfterEach
    void tearDown() {

        properties.setBatchSize(
                originalBatchSize);

        transactionTemplate.executeWithoutResult(
                transactionStatus -> {

            // Bildirimleri kullanicilardan once temizle.
            if (customer != null && customer.getId() != null) {
                jdbcTemplate.update(
                        "DELETE FROM notifications WHERE recipient_id = ?",
                        customer.getId());
            }

            if (owner != null && owner.getId() != null) {
                jdbcTemplate.update(
                        "DELETE FROM notifications WHERE recipient_id = ?",
                        owner.getId());
            }

            if (!appointmentIds.isEmpty()) {

                appointmentRepository
                        .deleteAllByIdInBatch(
                                appointmentIds);

                appointmentRepository.flush();
            }

            if (employee != null
                    && employee.getId() != null) {

                employeeRepository.deleteById(
                        employee.getId());

                employeeRepository.flush();
            }

            if (service != null
                    && service.getId() != null) {

                barberServiceRepository.deleteById(
                        service.getId());

                barberServiceRepository.flush();
            }

            if (shop != null
                    && shop.getId() != null) {

                barberShopRepository.deleteById(
                        shop.getId());

                barberShopRepository.flush();
            }

            if (customer != null
                    && customer.getId() != null) {

                userRepository.deleteById(
                        customer.getId());
            }

            if (owner != null
                    && owner.getId() != null) {

                userRepository.deleteById(
                        owner.getId());
            }

            userRepository.flush();
        });
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User createUser(
            String name,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                UUID.randomUUID()
                        + "@example.com");

        user.setPassword(
                passwordEncoder.encode(
                        "GucluSifre123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Long createAppointment(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        Long appointmentId =
                transactionTemplate.execute(
                        transactionStatus -> {

            Appointment appointment =
                    new Appointment();

            appointment.setCustomer(customer);
            appointment.setBarberShop(shop);
            appointment.setEmployee(employee);
            appointment.setService(service);

            appointment.setServiceName(
                    service.getName());

            appointment.setTotalPrice(
                    service.getPrice());

            appointment.setDurationMinutes(
                    service.getDurationMinutes());

            appointment.setStartDateTime(
                    startDateTime);

            appointment.setEndDateTime(
                    startDateTime.plusMinutes(
                            service.getDurationMinutes()));

            appointment.setStatus(status);

            appointment.setCustomerNote(
                    "Automation test appointment");

            return appointmentRepository
                    .saveAndFlush(appointment)
                    .getId();
        });

        appointmentIds.add(appointmentId);

        return appointmentId;
    }

    private Appointment getAppointment(
            Long appointmentId) {

        return appointmentRepository
                .findById(appointmentId)
                .orElseThrow();
    }

    private AppointmentStatus getStatus(
            Long appointmentId) {

        return getAppointment(
                appointmentId).getStatus();
    }

    private AppointmentAutomationResult
            runAutomation() {

        return automationService
                .processExpiredAppointments(NOW);
    }

    // ==========================================
    // 1. AUTOMATIC CANCELLATION
    // ==========================================

    @Test
    void shouldCancelExpiredPendingAppointment() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(appointmentId));

        assertEquals(
                1,
                result.getCancelledAppointments());

        assertEquals(
                0,
                result.getFailedAppointments());
    }

    @Test
    void shouldCancelPendingAppointmentStartingExactlyNow() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW);

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(appointmentId));

        assertEquals(
                1,
                result.getCancelledAppointments());
    }

    @Test
    void shouldNotCancelFuturePendingAppointment() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.plusHours(1));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.PENDING,
                getStatus(appointmentId));

        assertEquals(
                0,
                result.getCancelledAppointments());
    }

    @Test
    void shouldSetAutomaticCancellationReason() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        runAutomation();

        Appointment appointment =
                getAppointment(appointmentId);

        assertEquals(
                "Randevu baslangic saatine kadar "
                + "isletme tarafindan onaylanmadi.",
                appointment.getCancellationReason());
    }

    @Test
    void shouldPreserveAppointmentSnapshotAfterCancellation() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        runAutomation();

        Appointment appointment =
                getAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.CANCELLED,
                appointment.getStatus());

        assertEquals(
                "Sac Kesimi",
                appointment.getServiceName());

        assertEquals(
                0,
                new BigDecimal("300.00")
                        .compareTo(
                                appointment.getTotalPrice()));

        assertEquals(
                30,
                appointment.getDurationMinutes());

        assertEquals(
                NOW.minusHours(1),
                appointment.getStartDateTime());

        assertEquals(
                NOW.minusMinutes(30),
                appointment.getEndDateTime());

        assertEquals(
                "Automation test appointment",
                appointment.getCustomerNote());
    }

    // ==========================================
    // 2. AUTOMATIC NO_SHOW
    // ==========================================

    @Test
    void shouldMarkExpiredConfirmedAppointmentAsNoShow() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(appointmentId));

        assertEquals(
                1,
                result.getNoShowAppointments());

        assertEquals(
                0,
                result.getFailedAppointments());
    }

    @Test
    void shouldMarkConfirmedAppointmentEndingExactlyNowAsNoShow() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusMinutes(30));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(appointmentId));

        assertEquals(
                1,
                result.getNoShowAppointments());
    }

    @Test
    void shouldNotMarkConfirmedAppointmentBeforeEndTimeAsNoShow() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusMinutes(15));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                getStatus(appointmentId));

        assertEquals(
                0,
                result.getNoShowAppointments());
    }

    @Test
    void shouldNotChangeFutureConfirmedAppointment() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.plusHours(1));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                getStatus(appointmentId));

        assertEquals(
                0,
                result.getNoShowAppointments());
    }

    @Test
    void shouldNotSetCancellationReasonForNoShow() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        runAutomation();

        Appointment appointment =
                getAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.NO_SHOW,
                appointment.getStatus());

        assertNull(
                appointment.getCancellationReason());
    }

    // ==========================================
    // 3. OVERDUE IN_PROGRESS APPOINTMENTS
    // ==========================================

    @Test
    void shouldDetectOverdueInProgressAppointment() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusHours(1));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                1L,
                result.getOverdueAppointments());

        assertEquals(
                AppointmentStatus.IN_PROGRESS,
                getStatus(appointmentId));

        assertEquals(
                0,
                result.getTotalUpdatedAppointments());
    }

    @Test
    void shouldDetectInProgressAppointmentEndingExactlyNow() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusMinutes(30));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                1L,
                result.getOverdueAppointments());

        assertEquals(
                AppointmentStatus.IN_PROGRESS,
                getStatus(appointmentId));
    }

    @Test
    void shouldNotCountInProgressAppointmentBeforeEndTime() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusMinutes(10));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                0L,
                result.getOverdueAppointments());

        assertEquals(
                AppointmentStatus.IN_PROGRESS,
                getStatus(appointmentId));
    }

    // ==========================================
    // 4. TERMINAL STATUS PROTECTION
    // ==========================================

    @Test
    void shouldNotChangeCompletedAppointment() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.COMPLETED,
                        NOW.minusHours(2));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.COMPLETED,
                getStatus(appointmentId));

        assertFalse(result.hasActivity());
    }

    @Test
    void shouldNotChangeCancelledAppointment() {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CANCELLED,
                        NOW.minusHours(2));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(appointmentId));

        assertFalse(result.hasActivity());
    }

    @Test
    void shouldNotChangeRejectedAndNoShowAppointments() {

        Long rejectedId =
                createAppointment(
                        AppointmentStatus.REJECTED,
                        NOW.minusHours(2));

        Long noShowId =
                createAppointment(
                        AppointmentStatus.NO_SHOW,
                        NOW.minusHours(3));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                AppointmentStatus.REJECTED,
                getStatus(rejectedId));

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(noShowId));

        assertFalse(result.hasActivity());
    }

    // ==========================================
    // 5. IDEMPOTENCY AND BATCH PROCESSING
    // ==========================================

    @Test
    void shouldNotUpdateSameAppointmentsTwice() {

        Long pendingId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        Long confirmedId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(2));

        AppointmentAutomationResult firstResult =
                runAutomation();

        assertEquals(
                2,
                firstResult.getTotalUpdatedAppointments());

        AppointmentAutomationResult secondResult =
                runAutomation();

        assertEquals(
                0,
                secondResult.getTotalUpdatedAppointments());

        assertFalse(secondResult.hasActivity());

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(pendingId));

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(confirmedId));
    }

    @Test
    void shouldProcessPendingConfirmedAndOverdueTogether() {

        Long pendingId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        Long confirmedId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(2));

        Long inProgressId =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusHours(3));

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                1,
                result.getCancelledAppointments());

        assertEquals(
                1,
                result.getNoShowAppointments());

        assertEquals(
                1L,
                result.getOverdueAppointments());

        assertEquals(
                2,
                result.getTotalUpdatedAppointments());

        assertEquals(
                0,
                result.getSkippedAppointments());

        assertEquals(
                0,
                result.getFailedAppointments());

        assertTrue(result.hasActivity());

        assertFalse(result.hasFailures());

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(pendingId));

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(confirmedId));

        assertEquals(
                AppointmentStatus.IN_PROGRESS,
                getStatus(inProgressId));
    }

    @Test
    void shouldRespectBatchSizeAndProcessRemainingNextRun() {

        properties.setBatchSize(2);

        Long oldestId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(3));

        Long secondId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(2));

        Long newestId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        AppointmentAutomationResult firstResult =
                runAutomation();

        assertEquals(
                2,
                firstResult.getCancelledAppointments());

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(oldestId));

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(secondId));

        assertEquals(
                AppointmentStatus.PENDING,
                getStatus(newestId));

        AppointmentAutomationResult secondResult =
                runAutomation();

        assertEquals(
                1,
                secondResult.getCancelledAppointments());

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(newestId));
    }

    @Test
    void shouldCountAllOverdueAppointmentsRegardlessOfBatchSize() {

        properties.setBatchSize(2);

        for (int i = 0; i < 5; i++) {

            createAppointment(
                    AppointmentStatus.IN_PROGRESS,
                    NOW.minusHours(i + 1));
        }

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                5L,
                result.getOverdueAppointments());

        assertEquals(
                0,
                result.getTotalUpdatedAppointments());

        for (Long appointmentId : appointmentIds) {

            assertEquals(
                    AppointmentStatus.IN_PROGRESS,
                    getStatus(appointmentId));
        }
    }

    // ==========================================
    // 6. PARAMETER AND RECORD VALIDATION
    // ==========================================

    @Test
    void shouldReturnEmptyResultWhenNoAppointmentsExist() {

        AppointmentAutomationResult result =
                runAutomation();

        assertEquals(
                0,
                result.getCancelledAppointments());

        assertEquals(
                0,
                result.getNoShowAppointments());

        assertEquals(
                0L,
                result.getOverdueAppointments());

        assertEquals(
                0,
                result.getSkippedAppointments());

        assertEquals(
                0,
                result.getFailedAppointments());

        assertEquals(
                0,
                result.getTotalUpdatedAppointments());

        assertFalse(result.hasActivity());

        assertFalse(result.hasFailures());
    }

    @Test
    void shouldRejectNullAutomationTime() {

        assertThrows(
                IllegalArgumentException.class,
                () -> automationService
                        .processExpiredAppointments(null));
    }

    @Test
    void shouldRejectInvalidAppointmentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService
                        .cancelExpiredPendingAppointment(
                                -1L,
                                NOW));

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService
                        .markExpiredConfirmedAppointmentAsNoShow(
                                null,
                                NOW));
    }

    @Test
    void shouldSkipNonExistingAppointment() {

        assertFalse(
                transactionService
                        .cancelExpiredPendingAppointment(
                                Long.MAX_VALUE,
                                NOW));

        assertFalse(
                transactionService
                        .markExpiredConfirmedAppointmentAsNoShow(
                                Long.MAX_VALUE,
                                NOW));
    }

    @Test
    void shouldSkipAppointmentWhenCurrentStatusDoesNotMatch() {

        Long completedId =
                createAppointment(
                        AppointmentStatus.COMPLETED,
                        NOW.minusHours(2));

        boolean cancelled =
                transactionService
                        .cancelExpiredPendingAppointment(
                                completedId,
                                NOW);

        boolean markedNoShow =
                transactionService
                        .markExpiredConfirmedAppointmentAsNoShow(
                                completedId,
                                NOW);

        assertFalse(cancelled);

        assertFalse(markedNoShow);

        assertEquals(
                AppointmentStatus.COMPLETED,
                getStatus(completedId));
    }
}