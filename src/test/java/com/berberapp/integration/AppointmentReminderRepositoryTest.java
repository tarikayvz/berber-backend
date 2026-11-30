package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.Notification;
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

@Transactional
class AppointmentReminderRepositoryTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final LocalDateTime NOW =
        LocalDateTime.of(2030, 1, 15, 14, 0);

    private static final LocalDateTime REMINDER_UNTIL =
        NOW.plusMinutes(60);

    private static final int DEFAULT_BATCH_SIZE = 100;

    private static final BigDecimal PRICE =
        new BigDecimal("300.00");

    private static final int DURATION = 30;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User customer;

    private User otherCustomer;

    private User owner;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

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

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Test Barber Shop");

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

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(shop);

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(
            service.getName());

        appointment.setTotalPrice(PRICE);

        appointment.setDurationMinutes(DURATION);

        appointment.setStartDateTime(startDateTime);

        appointment.setEndDateTime(
            startDateTime.plusMinutes(DURATION));

        appointment.setStatus(status);

        appointment.setCustomerNote(
            "Test randevusu");

        return appointmentRepository
            .saveAndFlush(appointment);
    }

    // ==========================================
    // HELPER: CREATE NOTIFICATION
    // ==========================================

    private Notification createNotification(
            User recipient,
            NotificationType type,
            NotificationReferenceType referenceType,
            Long referenceId) {

        Notification notification =
            new Notification();

        notification.setRecipient(recipient);

        notification.setType(type);

        notification.setTitle(
            "Test bildirim basligi");

        notification.setMessage(
            "Test bildirim mesaji");

        notification.setReferenceType(
            referenceType);

        notification.setReferenceId(
            referenceId);

        notification.setDeduplicationKey(
            referenceType.name()
            + ":"
            + referenceId
            + ":"
            + type.name()
            + ":USER:"
            + recipient.getId());

        return notificationRepository
            .saveAndFlush(notification);
    }

    // ==========================================
    // HELPER: CREATE REMINDER
    // ==========================================

    private Notification createReminder(
            Appointment appointment) {

        return createNotification(
            appointment.getCustomer(),
            NotificationType.APPOINTMENT_REMINDER,
            NotificationReferenceType.APPOINTMENT,
            appointment.getId());
    }

    // ==========================================
    // HELPER: FIND APPOINTMENTS
    // ==========================================

    private List<Long> findAppointmentsRequiringReminder() {

        return findAppointmentsRequiringReminder(
            REMINDER_UNTIL,
            DEFAULT_BATCH_SIZE);
    }

    // ==========================================
    // HELPER: CUSTOM WINDOW AND BATCH SIZE
    // ==========================================

    private List<Long> findAppointmentsRequiringReminder(
            LocalDateTime reminderUntil,
            int batchSize) {

        return appointmentRepository
            .findAppointmentsRequiringReminder(

                AppointmentStatus.CONFIRMED,

                NOW,

                reminderUntil,

                NotificationReferenceType.APPOINTMENT,

                NotificationType.APPOINTMENT_REMINDER,

                PageRequest.of(0, batchSize));
    }

    // ==========================================
    // TEST 1: ELIGIBLE APPOINTMENT
    // ==========================================

    @Test
    void shouldFindConfirmedAppointmentWithinReminderWindow() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        List<Long> result =
            findAppointmentsRequiringReminder();

        assertEquals(
            List.of(appointment.getId()),
            result);
    }

    // ==========================================
    // TEST 2: MULTIPLE APPOINTMENTS
    // ==========================================

    @Test
    void shouldFindMultipleEligibleAppointments() {

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(15));

        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(45));

        List<Long> result =
            findAppointmentsRequiringReminder();

        assertEquals(
            List.of(
                first.getId(),
                second.getId()),
            result);
    }

    // ==========================================
    // TEST 3: PENDING
    // ==========================================

    @Test
    void shouldExcludePendingAppointments() {

        createAppointment(
            AppointmentStatus.PENDING,
            NOW.plusMinutes(30));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 4: CANCELLED
    // ==========================================

    @Test
    void shouldExcludeCancelledAppointments() {

        createAppointment(
            AppointmentStatus.CANCELLED,
            NOW.plusMinutes(30));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 5: REJECTED
    // ==========================================

    @Test
    void shouldExcludeRejectedAppointments() {

        createAppointment(
            AppointmentStatus.REJECTED,
            NOW.plusMinutes(30));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 6: IN PROGRESS
    // ==========================================

    @Test
    void shouldExcludeInProgressAppointments() {

        createAppointment(
            AppointmentStatus.IN_PROGRESS,
            NOW.plusMinutes(30));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 7: COMPLETED
    // ==========================================

    @Test
    void shouldExcludeCompletedAppointments() {

        createAppointment(
            AppointmentStatus.COMPLETED,
            NOW.plusMinutes(30));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 8: NO SHOW
    // ==========================================

    @Test
    void shouldExcludeNoShowAppointments() {

        createAppointment(
            AppointmentStatus.NO_SHOW,
            NOW.plusMinutes(30));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 9: PAST APPOINTMENT
    // ==========================================

    @Test
    void shouldExcludePastAppointments() {

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.minusMinutes(1));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 10: EXACT CURRENT TIME
    // ==========================================

    @Test
    void shouldExcludeAppointmentStartingExactlyNow() {

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW);

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 11: ONE MINUTE BEFORE
    // ==========================================

    @Test
    void shouldIncludeAppointmentStartingInOneMinute() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(1));

        assertEquals(
            List.of(appointment.getId()),
            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 12: EXACT REMINDER BOUNDARY
    // ==========================================

    @Test
    void shouldIncludeAppointmentStartingExactlyIn60Minutes() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(60));

        assertEquals(
            List.of(appointment.getId()),
            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 13: OUTSIDE REMINDER WINDOW
    // ==========================================

    @Test
    void shouldExcludeAppointmentStartingIn61Minutes() {

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(61));

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 14: EXISTING REMINDER
    // ==========================================

    @Test
    void shouldExcludeAppointmentWithExistingReminder() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        createReminder(appointment);

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 15: READ REMINDER
    // ==========================================

    @Test
    void shouldExcludeAppointmentWithReadReminder() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        Notification notification =
            createReminder(appointment);

        notification.markAsRead();

        notificationRepository
            .saveAndFlush(notification);

        assertTrue(notification.isRead());

        assertNotNull(notification.getReadAt());

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 16: DELETED REMINDER
    // ==========================================

    @Test
    void shouldExcludeAppointmentWithDeletedReminder() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        Notification notification =
            createReminder(appointment);

        notification.markAsDeleted();

        notificationRepository
            .saveAndFlush(notification);

        assertTrue(notification.isDeleted());

        assertNotNull(notification.getDeletedAt());

        assertTrue(
            findAppointmentsRequiringReminder()
                .isEmpty());
    }

    // ==========================================
    // TEST 17: DIFFERENT NOTIFICATION TYPE
    // ==========================================

    @Test
    void shouldIncludeAppointmentWithDifferentNotificationType() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        createNotification(

            customer,

            NotificationType.APPOINTMENT_CONFIRMED,

            NotificationReferenceType.APPOINTMENT,

            appointment.getId());

        assertEquals(
            List.of(appointment.getId()),
            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 18: DIFFERENT RECIPIENT
    // ==========================================

    @Test
    void shouldIncludeAppointmentWithReminderForDifferentRecipient() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        createNotification(

            otherCustomer,

            NotificationType.APPOINTMENT_REMINDER,

            NotificationReferenceType.APPOINTMENT,

            appointment.getId());

        assertEquals(
            List.of(appointment.getId()),
            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 19: DIFFERENT REFERENCE ID
    // ==========================================

    @Test
    void shouldIncludeAppointmentWithDifferentReminderReferenceId() {

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(15));

        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(45));

        createReminder(first);

        assertEquals(
            List.of(second.getId()),
            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 20: DIFFERENT REFERENCE TYPE
    // ==========================================

    @Test
    void shouldIncludeAppointmentWithDifferentReferenceType() {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        createNotification(

            customer,

            NotificationType.APPOINTMENT_REMINDER,

            NotificationReferenceType.BARBER_APPLICATION,

            appointment.getId());

        assertEquals(
            List.of(appointment.getId()),
            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 21: ORDER BY START DATE TIME
    // ==========================================

    @Test
    void shouldOrderAppointmentsByStartDateTimeAscending() {

        Appointment latest =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(55));

        Appointment earliest =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(10));

        Appointment middle =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        List<Long> result =
            findAppointmentsRequiringReminder();

        assertEquals(

            List.of(
                earliest.getId(),
                middle.getId(),
                latest.getId()),

            result);
    }

    // ==========================================
    // TEST 22: ORDER BY ID
    // ==========================================

    @Test
    void shouldOrderAppointmentsWithSameStartTimeById() {

        LocalDateTime startDateTime =
            NOW.plusMinutes(30);

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                startDateTime);

        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                startDateTime);

        Appointment third =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                startDateTime);

        assertEquals(

            List.of(
                first.getId(),
                second.getId(),
                third.getId()),

            findAppointmentsRequiringReminder());
    }

    // ==========================================
    // TEST 23: BATCH SIZE
    // ==========================================

    @Test
    void shouldRespectBatchSizeLimit() {

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(10));

        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(20));

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(30));

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(40));

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(50));

        List<Long> result =
            findAppointmentsRequiringReminder(
                REMINDER_UNTIL,
                2);

        assertEquals(2, result.size());

        assertEquals(

            List.of(
                first.getId(),
                second.getId()),

            result);
    }

    // ==========================================
    // TEST 24: EMPTY RESULT
    // ==========================================

    @Test
    void shouldReturnEmptyListWhenNoAppointmentsRequireReminder() {

        List<Long> result =
            findAppointmentsRequiringReminder();

        assertNotNull(result);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 25: CUSTOM REMINDER WINDOW
    // ==========================================

    @Test
    void shouldSupportCustomReminderWindow() {

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(15));

        Appointment boundary =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(30));

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(31));

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(60));

        List<Long> result =
            findAppointmentsRequiringReminder(
                NOW.plusMinutes(30),
                DEFAULT_BATCH_SIZE);

        assertEquals(

            List.of(
                first.getId(),
                boundary.getId()),

            result);
    }

    // ==========================================
    // TEST 26: MIXED SCENARIO
    // ==========================================

    @Test
    void shouldReturnOnlyEligibleAppointmentsInMixedScenario() {

        // Uygun randevu.

        Appointment eligibleFirst =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(10));

        // Onaylanmamis randevu.

        createAppointment(
            AppointmentStatus.PENDING,
            NOW.plusMinutes(15));

        // Iptal edilmis randevu.

        createAppointment(
            AppointmentStatus.CANCELLED,
            NOW.plusMinutes(20));

        // Hatirlatma gonderilmis randevu.

        Appointment alreadyReminded =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(25));

        createReminder(alreadyReminded);

        // Hatirlatmasi silinmis randevu.

        Appointment deletedReminder =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(35));

        Notification notification =
            createReminder(deletedReminder);

        notification.markAsDeleted();

        notificationRepository
            .saveAndFlush(notification);

        // Ikinci uygun randevu.

        Appointment eligibleSecond =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(45));

        // Gecmis randevu.

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.minusMinutes(10));

        // Hatirlatma araligi disindaki randevu.

        createAppointment(
            AppointmentStatus.CONFIRMED,
            NOW.plusMinutes(90));

        // Tam sinirdaki uygun randevu.

        Appointment eligibleThird =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusMinutes(60));

        List<Long> result =
            findAppointmentsRequiringReminder();

        assertEquals(3, result.size());

        assertEquals(

            List.of(
                eligibleFirst.getId(),
                eligibleSecond.getId(),
                eligibleThird.getId()),

            result);
    }
}