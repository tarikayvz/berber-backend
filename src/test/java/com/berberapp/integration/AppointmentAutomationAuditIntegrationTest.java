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

class AppointmentAutomationAuditIntegrationTest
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


    @Autowired private com.berberapp.repository.AuditLogRepository auditRepository;
    private void auditEvent(Long actor, String role, String action, String type, Long target, String reason, int count) {
        var rows = auditRepository.findAll((root, q, cb) -> cb.and(
            cb.equal(root.get("action"), com.berberapp.enums.AuditAction.valueOf(action)),
            cb.equal(root.get("targetType"), type), cb.equal(root.get("targetId"), target)));
        assertEquals(count, rows.size(), action);
        for (var row : rows) {
            assertEquals(actor, row.getActorUserId());
            assertEquals(role, row.getActorRole());
            assertEquals(com.berberapp.enums.AuditOutcome.SUCCESS, row.getOutcome());
            assertEquals(reason, row.getReasonCode());
            assertNotNull(row.getCreatedAt());
        }
    }

    @Test void automaticTransitionsAuditedOnce() {
        Long pending = createAppointment(AppointmentStatus.PENDING, NOW.minusHours(1));
        Long confirmed = createAppointment(AppointmentStatus.CONFIRMED, NOW.minusHours(2));
        runAutomation(); runAutomation();
        assertEquals(AppointmentStatus.CANCELLED, getStatus(pending));
        assertEquals(AppointmentStatus.NO_SHOW, getStatus(confirmed));
        auditEvent(null, "SYSTEM", "APPOINTMENT_CANCELLED", "APPOINTMENT", pending, "AUTOMATIC", 1);
        auditEvent(null, "SYSTEM", "APPOINTMENT_NO_SHOW", "APPOINTMENT", confirmed, "AUTOMATIC", 1);
    }
}
