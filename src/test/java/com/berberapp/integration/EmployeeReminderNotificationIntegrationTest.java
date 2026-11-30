package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.config.AppointmentReminderProperties;

import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.AppointmentReminderService;
import com.berberapp.service.AppointmentReminderTransactionService;
import com.berberapp.service.NotificationService;

class EmployeeReminderNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private AppointmentReminderService reminderService;

    @Autowired
    private AppointmentReminderTransactionService
            reminderTransactionService;

    @Autowired
    private AppointmentReminderProperties properties;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final BigDecimal PRICE =
            new BigDecimal("300.00");

    private static final int DURATION = 30;

    private static final NotificationType REMINDER =
            NotificationType.APPOINTMENT_REMINDER;

    // ==========================================
    // TEST DATA
    // ==========================================

    private TransactionTemplate transactionTemplate;

    private User customer;

    private User otherCustomer;

    private User owner;

    private User employeeAccount;

    private User otherEmployeeAccount;

    private BarberShop shop;

    private Employee employee;

    private Employee otherEmployee;

    private BarberService service;

    private LocalDateTime now;

    private int originalBatchSize;

    private int originalMinutesBefore;

    private boolean originalEnabled;

    private final List<Long> userIds =
            new ArrayList<>();

    private final List<Long> appointmentIds =
            new ArrayList<>();

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        transactionTemplate =
                new TransactionTemplate(
                        transactionManager);

        transactionTemplate.setPropagationBehavior(
                TransactionDefinition
                        .PROPAGATION_REQUIRES_NEW);

        transactionTemplate.setIsolationLevel(
                TransactionDefinition
                        .ISOLATION_READ_COMMITTED);

        originalBatchSize =
                properties.getBatchSize();

        originalMinutesBefore =
                properties.getMinutesBefore();

        originalEnabled =
                properties.isEnabled();

        properties.setBatchSize(100);

        properties.setMinutesBefore(60);

        properties.setEnabled(true);

        now = LocalDateTime.now(ZONE_ID)
                .truncatedTo(ChronoUnit.MICROS);

        userIds.clear();

        appointmentIds.clear();

        // Test verilerini olustur ve commit et.

        transactionTemplate.executeWithoutResult(
                status -> {

                    customer = createUser(
                            "Test Customer",
                            "CUSTOMER");

                    otherCustomer = createUser(
                            "Other Customer",
                            "CUSTOMER");

                    owner = createUser(
                            "Test Owner",
                            "BARBER_OWNER");

                    employeeAccount = createUser(
                            "Mehmet Yilmaz",
                            "EMPLOYEE");

                    otherEmployeeAccount = createUser(
                            "Ahmet Kaya",
                            "EMPLOYEE");

                    shop = createShop();

                    employee = createEmployee(
                            employeeAccount);

                    otherEmployee = createEmployee(
                            otherEmployeeAccount);

                    service = createBarberService();
                });
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @AfterEach
    void cleanUp() {

        try {

            if (transactionTemplate == null) {
                return;
            }

            transactionTemplate.executeWithoutResult(
                    status -> {

                        // 1. Bildirimleri sil.

                        for (Long userId : userIds) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM notifications
                                    WHERE recipient_id = ?
                                    """,
                                    userId);
                        }

                        // 2. Randevulari sil.

                        for (Long appointmentId
                                : appointmentIds) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM appointments
                                    WHERE id = ?
                                    """,
                                    appointmentId);
                        }

                        // 3. Hizmeti sil.

                        if (service != null
                                && service.getId() != null) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM barber_services
                                    WHERE id = ?
                                    """,
                                    service.getId());
                        }

                        // 4. Calisanlari sil.

                        if (employee != null
                                && employee.getId() != null) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM employees
                                    WHERE id = ?
                                    """,
                                    employee.getId());
                        }

                        if (otherEmployee != null
                                && otherEmployee.getId() != null) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM employees
                                    WHERE id = ?
                                    """,
                                    otherEmployee.getId());
                        }

                        // 5. Isletmeyi sil.

                        if (shop != null
                                && shop.getId() != null) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM barber_shops
                                    WHERE id = ?
                                    """,
                                    shop.getId());
                        }

                        // 6. Kullanici hesaplarini sil.

                        for (Long userId : userIds) {

                            jdbcTemplate.update(
                                    """
                                    DELETE FROM users
                                    WHERE id = ?
                                    """,
                                    userId);
                        }
                    });

        } finally {

            // Degistirilen ayarlari geri yukle.

            properties.setBatchSize(
                    originalBatchSize);

            properties.setMinutesBefore(
                    originalMinutesBefore);

            properties.setEnabled(
                    originalEnabled);
        }
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(
            String name,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                UUID.randomUUID() + "@example.com");

        user.setPassword("TestPassword123!");

        user.setPhone("05551234567");

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        User savedUser =
                userRepository.saveAndFlush(user);

        userIds.add(savedUser.getId());

        return savedUser;
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop =
                new BarberShop();

        barberShop.setName(
                "Test Premium Barber");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress(
                "Test Mahallesi No 10");

        barberShop.setPhone("05551234567");

        barberShop.setDescription(
                "Test isletmesi");

        barberShop.setOwner(owner);

        return barberShopRepository
                .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(
            User account) {

        Employee newEmployee =
                new Employee();

        newEmployee.setName(
                account.getName());

        newEmployee.setPhone(
                account.getPhone());

        newEmployee.setSpecialization(
                "Sac kesimi");

        newEmployee.setDescription(
                "Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(shop);

        newEmployee.setUser(account);

        return employeeRepository
                .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================

    private BarberService createBarberService() {

        BarberService barberService =
                new BarberService();

        barberService.setName(
                "Sac Kesimi");

        barberService.setDescription(
                "Test hizmeti");

        barberService.setPrice(PRICE);

        barberService.setDurationMinutes(
                DURATION);

        barberService.setActive(true);

        barberService.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(barberService);
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT
    // ==========================================

    private Appointment createAppointment(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        return transactionTemplate.execute(
                transactionStatus -> {

                    Appointment appointment =
                            new Appointment();

                    appointment.setCustomer(
                            userRepository.getReferenceById(
                                    customer.getId()));

                    appointment.setBarberShop(
                            barberShopRepository
                                    .getReferenceById(
                                            shop.getId()));

                    appointment.setEmployee(
                            employeeRepository
                                    .getReferenceById(
                                            employee.getId()));

                    appointment.setService(
                            barberServiceRepository
                                    .getReferenceById(
                                            service.getId()));

                    appointment.setServiceName(
                            service.getName());

                    appointment.setTotalPrice(PRICE);

                    appointment.setDurationMinutes(
                            DURATION);

                    appointment.setStartDateTime(
                            startDateTime);

                    appointment.setEndDateTime(
                            startDateTime.plusMinutes(
                                    DURATION));

                    appointment.setStatus(status);

                    appointment.setCustomerNote(
                            "Test randevusu");

                    Appointment savedAppointment =
                            appointmentRepository
                                    .saveAndFlush(
                                            appointment);

                    appointmentIds.add(
                            savedAppointment.getId());

                    return savedAppointment;
                });
    }

    // ==========================================
    // HELPER: CREATE ELIGIBLE APPOINTMENT
    // ==========================================

    private Appointment createEligibleAppointment() {

        return createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
    }

    // ==========================================
    // HELPER: GET NOTIFICATIONS
    // ==========================================

    private List<NotificationResponse>
            getNotifications(User recipient) {

        return notificationService
                .getNotifications(
                        recipient.getEmail(),
                        0,
                        100)
                .getContent();
    }

    // ==========================================
    // HELPER: GET REMINDERS
    // ==========================================

    private List<NotificationResponse>
            getReminders(User recipient) {

        return getNotifications(recipient)
                .stream()
                .filter(notification ->
                        notification.getType()
                                == REMINDER)
                .toList();
    }

    // ==========================================
    // HELPER: DEDUPLICATION KEY
    // ==========================================

    private String reminderKey(
            Long appointmentId,
            Long recipientId) {

        return "APPOINTMENT:"
                + appointmentId
                + ":APPOINTMENT_REMINDER:USER:"
                + recipientId;
    }

    // ==========================================
    // HELPER: COUNT STORED REMINDERS
    // ==========================================

    private long countStoredReminders(
            Long appointmentId,
            Long recipientId) {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM notifications
                WHERE recipient_id = ?
                  AND reference_id = ?
                  AND reference_type = 'APPOINTMENT'
                  AND type = 'APPOINTMENT_REMINDER'
                """,
                Long.class,
                recipientId,
                appointmentId);

        return count == null ? 0L : count;
    }

    // ==========================================
    // HELPER: ASSERT REMINDER
    // ==========================================

    private NotificationResponse assertReminder(
            User recipient,
            Long appointmentId) {

        List<NotificationResponse> matching =
                getReminders(recipient)
                        .stream()
                        .filter(notification ->
                                appointmentId.equals(
                                        notification
                                            .getReferenceId()))
                        .toList();

        assertEquals(
                1,
                matching.size(),
                "Expected exactly one reminder");

        NotificationResponse notification =
                matching.get(0);

        assertEquals(
                REMINDER,
                notification.getType());

        assertEquals(
                NotificationReferenceType.APPOINTMENT,
                notification.getReferenceType());

        assertEquals(
                appointmentId,
                notification.getReferenceId());

        assertNotNull(notification.getId());

        assertNotNull(notification.getTitle());

        assertFalse(
                notification.getTitle().isBlank());

        assertNotNull(notification.getMessage());

        assertFalse(
                notification.getMessage().isBlank());

        assertNotNull(notification.getCreatedAt());

        assertEquals(
                1L,
                countStoredReminders(
                        appointmentId,
                        recipient.getId()));

        assertTrue(
                notificationRepository
                        .existsByDeduplicationKey(
                                reminderKey(
                                        appointmentId,
                                        recipient.getId())));

        return notification;
    }

    // ==========================================
    // HELPER: ASSERT NO REMINDER
    // ==========================================

    private void assertNoStoredReminder(
            User recipient,
            Long appointmentId) {

        assertEquals(
                0L,
                countStoredReminders(
                        appointmentId,
                        recipient.getId()));

        assertFalse(
                notificationRepository
                        .existsByDeduplicationKey(
                                reminderKey(
                                        appointmentId,
                                        recipient.getId())));
    }

    // ==========================================
    // HELPER: RECIPIENT ISOLATION
    // ==========================================

    private void assertUnrelatedRecipientsHaveNoNotifications() {

        assertTrue(
                getNotifications(owner).isEmpty());

        assertTrue(
                getNotifications(otherCustomer)
                        .isEmpty());

        assertTrue(
                getNotifications(otherEmployeeAccount)
                        .isEmpty());
    }

    // ==========================================
    // HELPER: ASSERT PROCESS RESULT
    // ==========================================

    private void assertProcessResult(
            AppointmentReminderService.ReminderResult result,
            int scanned,
            int created) {

        assertEquals(
                scanned,
                result.scanned());

        assertEquals(
                created,
                result.created());

        assertEquals(
                0,
                result.failed());

        assertEquals(
                scanned - created,
                result.skipped());

        assertEquals(
                result.scanned(),
                result.created()
                        + result.skipped()
                        + result.failed());
    }

    // ==========================================
    // HELPER: CREATE EXISTING REMINDER
    // ==========================================

    private void createExistingReminder(
            User recipient,
            Appointment appointment) {

        boolean created =
                notificationService.createNotification(
                        recipient.getId(),
                        REMINDER,
                        "Randevu Hatirlatmasi",
                        "Yaklasan test randevunuz var.",
                        NotificationReferenceType.APPOINTMENT,
                        appointment.getId());

        assertTrue(created);

        assertReminder(
                recipient,
                appointment.getId());
    }

    // ==========================================
    // HELPER: ASSERT EXCLUDED APPOINTMENT
    // ==========================================

    private void assertAppointmentExcluded(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        Appointment appointment =
                createAppointment(
                        status,
                        startDateTime);

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                0,
                0);

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        assertNoStoredReminder(
                customer,
                appointment.getId());

        assertNoStoredReminder(
                employeeAccount,
                appointment.getId());

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 1
    // CUSTOMER REMINDER
    // ==========================================

    @Test
    void shouldCreateCustomerReminderWhenEmployeeHasAccount() {

        Appointment appointment =
                createEligibleAppointment();

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        NotificationResponse notification =
                assertReminder(
                        customer,
                        appointment.getId());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertEquals(
                1L,
                notificationService
                        .getUnreadCount(
                                customer.getEmail())
                        .getUnreadCount());

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 2
    // EMPLOYEE REMINDER
    // ==========================================

    @Test
    void shouldCreateReminderForAssignedEmployee() {

        Appointment appointment =
                createEligibleAppointment();

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        NotificationResponse notification =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertEquals(
                1L,
                notificationService
                        .getUnreadCount(
                                employeeAccount.getEmail())
                        .getUnreadCount());

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 3
    // BOTH CUSTOMER AND EMPLOYEE
    // ==========================================

    @Test
    void shouldCreateIndependentRemindersForBothRecipients() {

        Appointment appointment =
                createEligibleAppointment();

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        // created randevu sayisidir.
        // Bildirim sayisi degildir.

        assertProcessResult(
                result,
                1,
                1);

        NotificationResponse customerNotification =
                assertReminder(
                        customer,
                        appointment.getId());

        NotificationResponse employeeNotification =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        assertNotEquals(
                customerNotification.getId(),
                employeeNotification.getId());

        String customerKey =
                reminderKey(
                        appointment.getId(),
                        customer.getId());

        String employeeKey =
                reminderKey(
                        appointment.getId(),
                        employeeAccount.getId());

        assertNotEquals(
                customerKey,
                employeeKey);

        assertEquals(
                1L,
                countStoredReminders(
                        appointment.getId(),
                        customer.getId()));

        assertEquals(
                1L,
                countStoredReminders(
                        appointment.getId(),
                        employeeAccount.getId()));

        assertUnrelatedRecipientsHaveNoNotifications();

        Appointment savedAppointment =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                savedAppointment.getStatus());

        assertEquals(
                appointment.getStartDateTime(),
                savedAppointment.getStartDateTime());

        assertEquals(
                appointment.getEndDateTime(),
                savedAppointment.getEndDateTime());
    }

    // ==========================================
    // TEST 4
    // DUPLICATE REMINDERS
    // ==========================================

    @Test
    void shouldPreventDuplicateRemindersForBothRecipients() {

        Appointment appointment =
                createEligibleAppointment();

        AppointmentReminderService.ReminderResult first =
                reminderService.processReminders();

        assertProcessResult(
                first,
                1,
                1);

        NotificationResponse firstCustomerNotification =
                assertReminder(
                        customer,
                        appointment.getId());

        NotificationResponse firstEmployeeNotification =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        AppointmentReminderService.ReminderResult second =
                reminderService.processReminders();

        assertProcessResult(
                second,
                0,
                0);

        AppointmentReminderService.ReminderResult third =
                reminderService.processReminders();

        assertProcessResult(
                third,
                0,
                0);

        // Repository secimini atlayarak
        // transaction servisini tekrar cagir.

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        NotificationResponse remainingCustomerNotification =
                assertReminder(
                        customer,
                        appointment.getId());

        NotificationResponse remainingEmployeeNotification =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        assertEquals(
                firstCustomerNotification.getId(),
                remainingCustomerNotification.getId());

        assertEquals(
                firstEmployeeNotification.getId(),
                remainingEmployeeNotification.getId());

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 5
    // CUSTOMER REMINDER ALREADY EXISTS
    // ==========================================

    @Test
    void shouldCreateMissingEmployeeReminder() {

        Appointment appointment =
                createEligibleAppointment();

        createExistingReminder(
                customer,
                appointment);

        NotificationResponse existingCustomerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        assertNoStoredReminder(
                employeeAccount,
                appointment.getId());

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        NotificationResponse customerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        NotificationResponse employeeReminder =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        assertEquals(
                existingCustomerReminder.getId(),
                customerReminder.getId());

        assertNotEquals(
                customerReminder.getId(),
                employeeReminder.getId());

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 6
    // EMPLOYEE REMINDER ALREADY EXISTS
    // ==========================================

    @Test
    void shouldCreateMissingCustomerReminder() {

        Appointment appointment =
                createEligibleAppointment();

        createExistingReminder(
                employeeAccount,
                appointment);

        NotificationResponse existingEmployeeReminder =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        assertNoStoredReminder(
                customer,
                appointment.getId());

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        NotificationResponse employeeReminder =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        NotificationResponse customerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        assertEquals(
                existingEmployeeReminder.getId(),
                employeeReminder.getId());

        assertNotEquals(
                customerReminder.getId(),
                employeeReminder.getId());

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 7
    // EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldOnlyNotifyCustomerWhenEmployeeHasNoAccount() {

        transactionTemplate.executeWithoutResult(
                status -> {

                    Employee savedEmployee =
                            employeeRepository
                                    .findById(employee.getId())
                                    .orElseThrow();

                    savedEmployee.setUser(null);

                    employeeRepository
                            .saveAndFlush(savedEmployee);
                });

        Appointment appointment =
                createEligibleAppointment();

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        assertReminder(
                customer,
                appointment.getId());

        assertNoStoredReminder(
                employeeAccount,
                appointment.getId());

        // Hesabi olmayan calisan nedeniyle
        // randevu tekrar tekrar secilmemelidir.

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 8
    // INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldOnlyNotifyCustomerWhenEmployeeInactive() {

        Appointment appointment =
                createEligibleAppointment();

        transactionTemplate.executeWithoutResult(
                status -> {

                    Employee savedEmployee =
                            employeeRepository
                                    .findById(employee.getId())
                                    .orElseThrow();

                    savedEmployee.setActive(false);

                    employeeRepository
                            .saveAndFlush(savedEmployee);
                });

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        assertReminder(
                customer,
                appointment.getId());

        assertNoStoredReminder(
                employeeAccount,
                appointment.getId());

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 9
    // INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldOnlyNotifyCustomerWhenEmployeeAccountInactive() {

        Appointment appointment =
                createEligibleAppointment();

        transactionTemplate.executeWithoutResult(
                status -> {

                    User savedAccount =
                            userRepository
                                    .findById(
                                            employeeAccount
                                                .getId())
                                    .orElseThrow();

                    savedAccount.setActive(false);

                    userRepository
                            .saveAndFlush(savedAccount);
                });

        AppointmentReminderService.ReminderResult result =
                reminderService.processReminders();

        assertProcessResult(
                result,
                1,
                1);

        assertReminder(
                customer,
                appointment.getId());

        // Pasif hesap icin dogrudan DB kontrolu.

        assertNoStoredReminder(
                employeeAccount,
                appointment.getId());

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 10
    // PENDING APPOINTMENT
    // ==========================================

    @Test
    void shouldNotNotifyEitherRecipientForPendingAppointment() {

        assertAppointmentExcluded(
                AppointmentStatus.PENDING,
                now.plusMinutes(30));
    }

    // ==========================================
    // TEST 11
    // CANCELLED APPOINTMENT
    // ==========================================

    @Test
    void shouldNotNotifyEitherRecipientForCancelledAppointment() {

        assertAppointmentExcluded(
                AppointmentStatus.CANCELLED,
                now.plusMinutes(30));
    }

    // ==========================================
    // TEST 12
    // APPOINTMENT ALREADY STARTED
    // ==========================================

    @Test
    void shouldNotNotifyEitherRecipientForStartedAppointment() {

        assertAppointmentExcluded(
                AppointmentStatus.CONFIRMED,
                now.minusMinutes(10));
    }

    // ==========================================
    // TEST 13
    // OUTSIDE REMINDER WINDOW
    // ==========================================

    @Test
    void shouldNotNotifyEitherRecipientOutsideReminderWindow() {

        assertAppointmentExcluded(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(90));
    }

    // ==========================================
    // TEST 14
    // READ EMPLOYEE REMINDER
    // ==========================================

    @Test
    void shouldNotRecreateReadEmployeeReminder() {

        Appointment appointment =
                createEligibleAppointment();

        assertProcessResult(
                reminderService.processReminders(),
                1,
                1);

        NotificationResponse customerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        NotificationResponse employeeReminder =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        NotificationResponse readNotification =
                notificationService.markAsRead(
                        employeeReminder.getId(),
                        employeeAccount.getEmail());

        assertTrue(
                readNotification.isRead());

        assertNotNull(
                readNotification.getReadAt());

        assertEquals(
                0L,
                notificationService
                        .getUnreadCount(
                                employeeAccount.getEmail())
                        .getUnreadCount());

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        NotificationResponse remainingEmployeeReminder =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        assertEquals(
                employeeReminder.getId(),
                remainingEmployeeReminder.getId());

        assertTrue(
                remainingEmployeeReminder.isRead());

        assertEquals(
                readNotification.getReadAt(),
                remainingEmployeeReminder.getReadAt());

        NotificationResponse remainingCustomerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        assertEquals(
                customerReminder.getId(),
                remainingCustomerReminder.getId());

        assertFalse(
                remainingCustomerReminder.isRead());

        assertUnrelatedRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 15
    // DELETED EMPLOYEE REMINDER
    // ==========================================

    @Test
    void shouldNotRecreateDeletedEmployeeReminder() {

        Appointment appointment =
                createEligibleAppointment();

        assertProcessResult(
                reminderService.processReminders(),
                1,
                1);

        NotificationResponse customerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        NotificationResponse employeeReminder =
                assertReminder(
                        employeeAccount,
                        appointment.getId());

        notificationService.deleteNotification(
                employeeReminder.getId(),
                employeeAccount.getEmail());

        assertTrue(
                getReminders(employeeAccount)
                        .isEmpty());

        assertEquals(
                0L,
                notificationService
                        .getUnreadCount(
                                employeeAccount.getEmail())
                        .getUnreadCount());

        String employeeKey =
                reminderKey(
                        appointment.getId(),
                        employeeAccount.getId());

        assertTrue(
                notificationRepository
                        .existsByDeduplicationKey(
                                employeeKey));

        assertTrue(
                notificationRepository
                        .findByDeduplicationKey(
                                employeeKey)
                        .orElseThrow()
                        .isDeleted());

        assertProcessResult(
                reminderService.processReminders(),
                0,
                0);

        assertFalse(
                reminderTransactionService
                        .createReminder(
                                appointment.getId()));

        assertEquals(
                1L,
                countStoredReminders(
                        appointment.getId(),
                        employeeAccount.getId()));

        assertTrue(
                notificationRepository
                        .findByDeduplicationKey(
                                employeeKey)
                        .orElseThrow()
                        .isDeleted());

        assertTrue(
                getReminders(employeeAccount)
                        .isEmpty());

        NotificationResponse remainingCustomerReminder =
                assertReminder(
                        customer,
                        appointment.getId());

        assertEquals(
                customerReminder.getId(),	
                remainingCustomerReminder.getId());

        assertFalse(
                remainingCustomerReminder.isRead());

        assertUnrelatedRecipientsHaveNoNotifications();
    }
}