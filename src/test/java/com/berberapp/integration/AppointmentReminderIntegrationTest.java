package com.berberapp.integration;
import static org.junit.jupiter.api.Assertions.*;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
import java.time.temporal.ChronoUnit;
class AppointmentReminderIntegrationTest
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
    // ==========================================
    // TEST DATA
    // ==========================================
    private TransactionTemplate transactionTemplate;
    private User customer;
    private User otherCustomer;
    private User owner;
    private BarberShop shop;
    private Employee employee;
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
            new TransactionTemplate(transactionManager);
        transactionTemplate.setPropagationBehavior(
            TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transactionTemplate.setIsolationLevel(
            TransactionDefinition.ISOLATION_READ_COMMITTED);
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
        transactionTemplate.executeWithoutResult(status -> {
            customer = createUser(
                "Test Customer",
                "CUSTOMER");
            otherCustomer = createUser(
                "Other Customer",
                "CUSTOMER");
            owner = createUser(
                "Test Owner",
                "BARBER_OWNER");
            shop = createShop();
            employee = createEmployee();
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
                    // Once bildirimleri sil.
                    for (Long userId : userIds) {
                        jdbcTemplate.update(
                            """
                            DELETE FROM notifications
                            WHERE recipient_id = ?
                            """,
                            userId);
                    }
                    // Sonra randevulari sil.
                    for (Long appointmentId :
                            appointmentIds) {
                        jdbcTemplate.update(
                            """
                            DELETE FROM appointments
                            WHERE id = ?
                            """,
                            appointmentId);
                    }
                    // Hizmeti sil.
                    if (service != null
                            && service.getId() != null) {
                        jdbcTemplate.update(
                            """
                            DELETE FROM barber_services
                            WHERE id = ?
                            """,
                            service.getId());
                    }
                    // Calisani sil.
                    if (employee != null
                            && employee.getId() != null) {
                        jdbcTemplate.update(
                            """
                            DELETE FROM employees
                            WHERE id = ?
                            """,
                            employee.getId());
                    }
                    // Isletmeyi sil.
                    if (shop != null
                            && shop.getId() != null) {
                        jdbcTemplate.update(
                            """
                            DELETE FROM barber_shops
                            WHERE id = ?
                            """,
                            shop.getId());
                    }
                    // En son kullanicilari sil.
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
            // Degistirilen ayarlari eski haline getir.
            properties.setBatchSize(originalBatchSize);
            properties.setMinutesBefore(
                originalMinutesBefore);
            properties.setEnabled(originalEnabled);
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
        User savedUser =
            userRepository.saveAndFlush(user);
        userIds.add(savedUser.getId());
        return savedUser;
    }
    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================
    private BarberShop createShop() {
        BarberShop barberShop = new BarberShop();
        barberShop.setName("Test Premium Barber");
        barberShop.setCity("Samsun");
        barberShop.setDistrict("Atakum");
        barberShop.setAddress("Test Mahallesi No 10");
        barberShop.setPhone("05551234567");
        barberShop.setDescription("Test isletmesi");
        barberShop.setOwner(owner);
        return barberShopRepository
            .saveAndFlush(barberShop);
    }
    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================
    private Employee createEmployee() {
        Employee newEmployee = new Employee();
        newEmployee.setName("Test Employee");
        newEmployee.setPhone("05551234568");
        newEmployee.setSpecialization("Sac kesimi");
        newEmployee.setDescription("Test calisani");
        newEmployee.setActive(true);
        newEmployee.setBarberShop(shop);
        return employeeRepository
            .saveAndFlush(newEmployee);
    }
    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================
    private BarberService createBarberService() {
        BarberService barberService =
            new BarberService();
        barberService.setName("Sac Kesimi");
        barberService.setDescription("Test hizmeti");
        barberService.setPrice(PRICE);
        barberService.setDurationMinutes(DURATION);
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
        return createAppointment(
            customer,
            status,
            startDateTime);
    }
    // ==========================================
    // HELPER: CREATE APPOINTMENT FOR CUSTOMER
    // ==========================================
    private Appointment createAppointment(
            User appointmentCustomer,
            AppointmentStatus status,
            LocalDateTime startDateTime) {
        return transactionTemplate.execute(
            transactionStatus -> {
                Appointment appointment =
                    new Appointment();
                appointment.setCustomer(
                    userRepository.getReferenceById(
                        appointmentCustomer.getId()));
                appointment.setBarberShop(
                    barberShopRepository.getReferenceById(
                        shop.getId()));
                appointment.setEmployee(
                    employeeRepository.getReferenceById(
                        employee.getId()));
                appointment.setService(
                    barberServiceRepository.getReferenceById(
                        service.getId()));
                appointment.setServiceName(
                    service.getName());
                appointment.setTotalPrice(PRICE);
                appointment.setDurationMinutes(DURATION);
                appointment.setStartDateTime(
                    startDateTime);
                appointment.setEndDateTime(
                    startDateTime.plusMinutes(DURATION));
                appointment.setStatus(status);
                appointment.setCustomerNote(
                    "Test randevusu");
                Appointment savedAppointment =
                    appointmentRepository
                        .saveAndFlush(appointment);
                appointmentIds.add(
                    savedAppointment.getId());
                return savedAppointment;
            });
    }
    // ==========================================
    // HELPER: GET NOTIFICATIONS
    // ==========================================
    private List<NotificationResponse> getNotifications(
            User recipient) {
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
    private List<NotificationResponse> getReminders(
            User recipient) {
        return getNotifications(recipient)
            .stream()
            .filter(notification ->
                notification.getType()
                    == NotificationType.APPOINTMENT_REMINDER)
            .toList();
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
                        notification.getReferenceId()))
                .toList();
        assertEquals(
            1,
            matching.size(),
            "Expected exactly one reminder");
        NotificationResponse notification =
            matching.get(0);
        assertEquals(
            NotificationType.APPOINTMENT_REMINDER,
            notification.getType());
        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            notification.getReferenceType());
        assertEquals(
            appointmentId,
            notification.getReferenceId());
        return notification;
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
        assertEquals(0, result.scanned());
        assertEquals(0, result.created());
        assertEquals(0, result.failed());
        assertFalse(
            reminderTransactionService.createReminder(
                appointment.getId()));
        assertTrue(
            getReminders(customer).isEmpty());
    }
    // ==========================================
    // TEST 1: CREATE REMINDER
    // ==========================================
    @Test
    void shouldCreateReminderForEligibleAppointment() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertEquals(1, result.scanned());
        assertEquals(1, result.created());
        assertEquals(0, result.skipped());
        assertEquals(0, result.failed());
        assertReminder(
            customer,
            appointment.getId());
    }
    // ==========================================
    // TEST 2: MULTIPLE REMINDERS
    // ==========================================
    @Test
    void shouldCreateRemindersForMultipleAppointments() {
        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(15));
        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(45));
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertEquals(2, result.scanned());
        assertEquals(2, result.created());
        assertEquals(0, result.failed());
        assertReminder(customer, first.getId());
        assertReminder(customer, second.getId());
        assertEquals(
            2,
            getReminders(customer).size());
    }
    // ==========================================
    // TEST 3: PENDING
    // ==========================================
    @Test
    void shouldNotCreateReminderForPendingAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.PENDING,
            now.plusMinutes(30));
    }
    // ==========================================
    // TEST 4: CANCELLED
    // ==========================================
    @Test
    void shouldNotCreateReminderForCancelledAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.CANCELLED,
            now.plusMinutes(30));
    }
    // ==========================================
    // TEST 5: REJECTED
    // ==========================================
    @Test
    void shouldNotCreateReminderForRejectedAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.REJECTED,
            now.plusMinutes(30));
    }
    // ==========================================
    // TEST 6: IN PROGRESS
    // ==========================================
    @Test
    void shouldNotCreateReminderForInProgressAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.IN_PROGRESS,
            now.plusMinutes(30));
    }
    // ==========================================
    // TEST 7: COMPLETED
    // ==========================================
    @Test
    void shouldNotCreateReminderForCompletedAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.COMPLETED,
            now.plusMinutes(30));
    }
    // ==========================================
    // TEST 8: NO SHOW
    // ==========================================
    @Test
    void shouldNotCreateReminderForNoShowAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.NO_SHOW,
            now.plusMinutes(30));
    }
    // ==========================================
    // TEST 9: PAST APPOINTMENT
    // ==========================================
    @Test
    void shouldNotCreateReminderForPastAppointment() {
        assertAppointmentExcluded(
            AppointmentStatus.CONFIRMED,
            now.minusMinutes(10));
    }
    // ==========================================
    // TEST 10: OUTSIDE REMINDER WINDOW
    // ==========================================
    @Test
    void shouldNotCreateReminderOutsideReminderWindow() {
        assertAppointmentExcluded(
            AppointmentStatus.CONFIRMED,
            now.plusMinutes(90));
    }
    // ==========================================
    // TEST 11: DUPLICATE REMINDER
    // ==========================================
    @Test
    void shouldPreventDuplicateReminders() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        AppointmentReminderService.ReminderResult first =
            reminderService.processReminders();
        AppointmentReminderService.ReminderResult second =
            reminderService.processReminders();
        AppointmentReminderService.ReminderResult third =
            reminderService.processReminders();
        assertEquals(1, first.created());
        assertEquals(0, second.scanned());
        assertEquals(0, second.created());
        assertEquals(0, third.created());
        // Repository secimini atlayarak tekrar dene.
        assertFalse(
            reminderTransactionService.createReminder(
                appointment.getId()));
        assertReminder(
            customer,
            appointment.getId());
        assertEquals(
            1,
            getReminders(customer).size());
    }
    // ==========================================
    // TEST 12: READ REMINDER
    // ==========================================
    @Test
    void shouldNotRecreateReadReminder() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        NotificationResponse notification =
            assertReminder(
                customer,
                appointment.getId());
        NotificationResponse readNotification =
            notificationService.markAsRead(
                notification.getId(),
                customer.getEmail());
        assertTrue(readNotification.isRead());
        assertNotNull(readNotification.getReadAt());
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertEquals(0, result.created());
        assertFalse(
            reminderTransactionService.createReminder(
                appointment.getId()));
        assertEquals(
            1,
            getReminders(customer).size());
        assertTrue(
            getReminders(customer).get(0).isRead());
    }
    // ==========================================
    // TEST 13: DELETED REMINDER
    // ==========================================
    @Test
    void shouldNotRecreateDeletedReminder() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        NotificationResponse notification =
            assertReminder(
                customer,
                appointment.getId());
        notificationService.deleteNotification(
            notification.getId(),
            customer.getEmail());
        assertTrue(
            getReminders(customer).isEmpty());
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertEquals(0, result.scanned());
        assertEquals(0, result.created());
        assertFalse(
            reminderTransactionService.createReminder(
                appointment.getId()));
        String key = reminderKey(
            appointment.getId(),
            customer.getId());
        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(key));
        assertTrue(
            notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow()
                .isDeleted());
        assertTrue(
            getReminders(customer).isEmpty());
    }
    // ==========================================
    // TEST 14: CORRECT RECIPIENT
    // ==========================================
    @Test
    void shouldSendReminderToCorrectCustomer() {
        Appointment appointment =
            createAppointment(
                otherCustomer,
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        assertReminder(
            otherCustomer,
            appointment.getId());
        assertTrue(
            getReminders(customer).isEmpty());
    }
    // ==========================================
    // TEST 15: OWNER ISOLATION
    // ==========================================
    @Test
    void shouldNotSendReminderToBarberOwner() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        assertReminder(
            customer,
            appointment.getId());
        assertTrue(
            getNotifications(owner).isEmpty());
    }
    // ==========================================
    // TEST 16: OTHER CUSTOMER ISOLATION
    // ==========================================
    @Test
    void shouldNotSendReminderToUnrelatedCustomer() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        assertReminder(
            customer,
            appointment.getId());
        assertTrue(
            getNotifications(otherCustomer).isEmpty());
    }
    // ==========================================
    // TEST 17: NOTIFICATION TYPE
    // ==========================================
    @Test
    void shouldUseCorrectReminderNotificationType() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        List<NotificationResponse> notifications =
            getNotifications(customer);
        assertEquals(1, notifications.size());
        assertEquals(
            NotificationType.APPOINTMENT_REMINDER,
            notifications.get(0).getType());
        assertEquals(
            appointment.getId(),
            notifications.get(0).getReferenceId());
    }
    // ==========================================
    // TEST 18: REFERENCE TYPE AND ID
    // ==========================================
    @Test
    void shouldUseCorrectAppointmentReference() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        NotificationResponse notification =
            assertReminder(
                customer,
                appointment.getId());
        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            notification.getReferenceType());
        assertEquals(
            appointment.getId(),
            notification.getReferenceId());
    }
    // ==========================================
    // TEST 19: NOTIFICATION CONTENT
    // ==========================================
    @Test
    void shouldCreateMeaningfulReminderContent() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        NotificationResponse notification =
            assertReminder(
                customer,
                appointment.getId());
        assertNotNull(notification.getTitle());
        assertFalse(notification.getTitle().isBlank());
        assertNotNull(notification.getMessage());
        assertFalse(notification.getMessage().isBlank());
        assertTrue(
            notification.getTitle().length() <= 255);
        assertTrue(
            notification.getMessage().length() <= 2000);
        assertNotNull(notification.getCreatedAt());
    }
    // ==========================================
    // TEST 20: DEFAULT UNREAD STATUS
    // ==========================================
    @Test
    void shouldCreateReminderAsUnread() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        reminderService.processReminders();
        NotificationResponse notification =
            assertReminder(
                customer,
                appointment.getId());
        assertFalse(notification.isRead());
        assertNull(notification.getReadAt());
        assertEquals(
            1L,
            notificationService
                .getUnreadCount(customer.getEmail())
                .getUnreadCount());
    }
    // ==========================================
    // TEST 21: MISSING APPOINTMENT
    // ==========================================
    @Test
    void shouldSkipMissingAppointment() {
        Long missingAppointmentId = Long.MAX_VALUE;
        assertFalse(
            appointmentRepository.existsById(
                missingAppointmentId));
        boolean created =
            reminderTransactionService.createReminder(
                missingAppointmentId);
        assertFalse(created);
        assertTrue(
            getReminders(customer).isEmpty());
    }
    // ==========================================
    // TEST 22: STATUS REVALIDATION
    // ==========================================
    @Test
    void shouldRevalidateAppointmentStatusBeforeReminder() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        Long appointmentId =
            appointment.getId();
        // Randevu secildikten sonra iptal edilmis olsun.
        transactionTemplate.executeWithoutResult(
            status -> {
                Appointment saved =
                    appointmentRepository
                        .findById(appointmentId)
                        .orElseThrow();
                saved.setStatus(
                    AppointmentStatus.CANCELLED);
                saved.setCancellationReason(
                    "Test iptal islemi");
                appointmentRepository.saveAndFlush(saved);
            });
        // Eski secimden gelen ID ile hatirlatma denenir.
        boolean created =
            reminderTransactionService.createReminder(
                appointmentId);
        assertFalse(created);
        assertTrue(
            getReminders(customer).isEmpty());
        assertEquals(
            AppointmentStatus.CANCELLED,
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow()
                .getStatus());
    }
    // ==========================================
    // TEST 23: PROCESS RESULT
    // ==========================================
    @Test
    void shouldReturnCorrectReminderProcessResult() {
        Appointment eligible =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(20));
        createAppointment(
            AppointmentStatus.PENDING,
            now.plusMinutes(30));
        createAppointment(
            AppointmentStatus.CANCELLED,
            now.plusMinutes(40));
        createAppointment(
            AppointmentStatus.CONFIRMED,
            now.plusMinutes(90));
        createAppointment(
            AppointmentStatus.CONFIRMED,
            now.minusMinutes(10));
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertEquals(1, result.scanned());
        assertEquals(1, result.created());
        assertEquals(0, result.skipped());
        assertEquals(0, result.failed());
        assertEquals(
            result.scanned(),
            result.created()
                + result.skipped()
                + result.failed());
        assertReminder(
            customer,
            eligible.getId());
    }
    // ==========================================
    // TEST 24: BATCH SIZE
    // ==========================================
    @Test
    void shouldRespectReminderBatchSize() {
        properties.setBatchSize(2);
        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(10));
        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(20));
        Appointment third =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        Appointment fourth =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(40));
        // Ilk batch.
        AppointmentReminderService.ReminderResult firstResult =
            reminderService.processReminders();
        assertEquals(2, firstResult.scanned());
        assertEquals(2, firstResult.created());
        assertEquals(0, firstResult.failed());
        assertReminder(customer, first.getId());
        assertReminder(customer, second.getId());
        assertEquals(
            2,
            getReminders(customer).size());
        // Ikinci batch.
        AppointmentReminderService.ReminderResult secondResult =
            reminderService.processReminders();
        assertEquals(2, secondResult.scanned());
        assertEquals(2, secondResult.created());
        assertEquals(0, secondResult.failed());
        assertReminder(customer, third.getId());
        assertReminder(customer, fourth.getId());
        assertEquals(
            4,
            getReminders(customer).size());
        // Artik islenecek randevu kalmadi.
        AppointmentReminderService.ReminderResult thirdResult =
            reminderService.processReminders();
        assertEquals(0, thirdResult.scanned());
        assertEquals(0, thirdResult.created());
    }
    // ==========================================
    // TEST 25: EMPTY RESULT
    // ==========================================
    @Test
    void shouldReturnEmptyResultWhenNoAppointmentsRequireReminder() {
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertNotNull(result);
        assertEquals(0, result.scanned());
        assertEquals(0, result.created());
        assertEquals(0, result.skipped());
        assertEquals(0, result.failed());
    }
    // ==========================================
    // TEST 26: INDEPENDENT TRANSACTION
    // ==========================================
    @Test
    void shouldCommitReminderInIndependentTransaction() {
        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));
        Long appointmentId =
            appointment.getId();
        String key = reminderKey(
            appointmentId,
            customer.getId());
        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(key));
        // Dis transaction baslatilir.
        transactionTemplate.executeWithoutResult(
            outerStatus -> {
                // REQUIRES_NEW ile ayri transaction acilir.
                boolean created =
                    reminderTransactionService
                        .createReminder(appointmentId);
                assertTrue(created);
                // Dis transaction rollback edilir.
                outerStatus.setRollbackOnly();
            });
        // Ic transaction commit edildigi icin
        // bildirim veritabaninda kalmalidir.
        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(key));
        assertReminder(
            customer,
            appointmentId);
    }
    // ==========================================
    // TEST 27: APPOINTMENT STATUS PRESERVATION
    // ==========================================
    @Test
    void shouldNotChangeAppointmentStatusWhenCreatingReminder() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30)
                    .truncatedTo(ChronoUnit.MICROS));

        Long appointmentId =
            appointment.getId();

        reminderService.processReminders();

        Appointment saved =
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow();

        assertEquals(
            AppointmentStatus.CONFIRMED,
            saved.getStatus());

        assertEquals(
            appointment.getStartDateTime(),
            saved.getStartDateTime());

        assertEquals(
            appointment.getEndDateTime(),
            saved.getEndDateTime());

        assertEquals(
            0,
            PRICE.compareTo(saved.getTotalPrice()));

        assertReminder(
            customer,
            appointmentId);
    }
    // ==========================================
    // TEST 28: MULTIPLE CUSTOMERS
    // ==========================================
    @Test
    void shouldCreateIndependentRemindersForDifferentCustomers() {
        Appointment first =
            createAppointment(
                customer,
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(15));
        Appointment second =
            createAppointment(
                otherCustomer,
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(45));
        AppointmentReminderService.ReminderResult result =
            reminderService.processReminders();
        assertEquals(2, result.scanned());
        assertEquals(2, result.created());
        assertEquals(0, result.failed());
        assertReminder(
            customer,
            first.getId());
        assertReminder(
            otherCustomer,
            second.getId());
        assertEquals(
            1,
            getReminders(customer).size());
        assertEquals(
            1,
            getReminders(otherCustomer).size());
        assertTrue(
            getReminders(owner).isEmpty());
        String firstKey = reminderKey(
            first.getId(),
            customer.getId());
        String secondKey = reminderKey(
            second.getId(),
            otherCustomer.getId());
        assertNotEquals(firstKey, secondKey);
        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(firstKey));
        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(secondKey));
    }
}
