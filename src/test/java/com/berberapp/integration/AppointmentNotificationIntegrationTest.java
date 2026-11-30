package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.test.context.transaction.TestTransaction;

import com.berberapp.dto.AppointmentRequest;
import com.berberapp.dto.AppointmentResponse;
import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.AppointmentService;
import com.berberapp.service.AppointmentStatusService;
import com.berberapp.service.AppointmentNotificationService;
import com.berberapp.service.AppointmentAutomationTransactionService;
import com.berberapp.service.NotificationService;

@Transactional
class AppointmentNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentStatusService appointmentStatusService;

    @Autowired
    private AppointmentNotificationService
        appointmentNotificationService;

    @Autowired
    private AppointmentAutomationTransactionService
        appointmentAutomationTransactionService;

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
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private EmployeeServiceAssignmentRepository
        assignmentRepository;

    @Autowired
    private EmployeeWorkingHoursRepository
        workingHoursRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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

    private User customer;

    private User otherCustomer;

    private User owner;

    private User otherOwner;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private LocalDateTime futureStart;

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

        otherOwner = createUser(
            "Other Owner",
            "BARBER_OWNER");

        shop = createShop(owner);

        employee = createEmployee(shop);

        service = createBarberService(shop);

        createAssignment(employee, service);

        LocalDate futureDate =
            LocalDate.now(ZONE_ID).plusDays(7);

        futureStart =
            futureDate.atTime(10, 0);

        createWorkingHours(
            employee,
            futureDate.getDayOfWeek());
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

        user.setPassword(
            passwordEncoder.encode("TestPassword123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop(User shopOwner) {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Test Barber Shop");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress("Test Mahallesi No 10");

        barberShop.setPhone("05551234567");

        barberShop.setDescription("Test isletmesi");

        barberShop.setOwner(shopOwner);

        return barberShopRepository
            .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(
            BarberShop barberShop) {

        Employee newEmployee = new Employee();

        newEmployee.setName("Test Employee");

        newEmployee.setPhone("05551234568");

        newEmployee.setSpecialization("Sac kesimi");

        newEmployee.setDescription("Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(barberShop);

        return employeeRepository
            .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE BARBER SERVICE
    // ==========================================

    private BarberService createBarberService(
            BarberShop barberShop) {

        BarberService barberService =
            new BarberService();

        barberService.setName("Sac Kesimi");

        barberService.setDescription("Test hizmeti");

        barberService.setPrice(PRICE);

        barberService.setDurationMinutes(DURATION);

        barberService.setActive(true);

        barberService.setBarberShop(barberShop);

        return barberServiceRepository
            .saveAndFlush(barberService);
    }

    // ==========================================
    // HELPER: CREATE ASSIGNMENT
    // ==========================================

    private void createAssignment(
            Employee assignedEmployee,
            BarberService assignedService) {

        EmployeeServiceAssignment assignment =
            new EmployeeServiceAssignment();

        assignment.setEmployee(assignedEmployee);

        assignment.setService(assignedService);

        assignmentRepository.saveAndFlush(assignment);
    }

    // ==========================================
    // HELPER: CREATE WORKING HOURS
    // ==========================================

    private void createWorkingHours(
            Employee assignedEmployee,
            DayOfWeek dayOfWeek) {

        EmployeeWorkingHours workingHours =
            new EmployeeWorkingHours();

        workingHours.setEmployee(assignedEmployee);

        workingHours.setDayOfWeek(dayOfWeek);

        workingHours.setStartTime(
            LocalTime.of(9, 0));

        workingHours.setEndTime(
            LocalTime.of(18, 0));

        workingHours.setWorkingDay(true);

        workingHoursRepository
            .saveAndFlush(workingHours);
    }

    // ==========================================
    // HELPER: CREATE REAL APPOINTMENT
    // ==========================================

    private AppointmentResponse createAppointment() {

        AppointmentRequest request =
            new AppointmentRequest();

        request.setEmployeeId(employee.getId());

        request.setServiceId(service.getId());

        request.setStartDateTime(futureStart);

        request.setCustomerNote("Test randevusu");

        return appointmentService.createAppointment(
            request,
            customer.getEmail());
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT FIXTURE
    // ==========================================

    private Appointment createAppointmentFixture(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(shop);

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(service.getName());

        appointment.setTotalPrice(PRICE);

        appointment.setDurationMinutes(DURATION);

        appointment.setStartDateTime(startDateTime);

        appointment.setEndDateTime(
            startDateTime.plusMinutes(DURATION));

        appointment.setStatus(status);

        appointment.setCustomerNote("Test randevusu");

        return appointmentRepository
            .saveAndFlush(appointment);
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
    // HELPER: COUNT NOTIFICATIONS
    // ==========================================

    private long countNotifications(
            User recipient,
            NotificationType type,
            Long appointmentId) {

        return getNotifications(recipient)
            .stream()
            .filter(item -> item.getType() == type)
            .filter(item ->
                appointmentId.equals(
                    item.getReferenceId()))
            .count();
    }

    // ==========================================
    // HELPER: ASSERT NOTIFICATION
    // ==========================================

    private NotificationResponse assertNotification(
            User recipient,
            NotificationType type,
            Long appointmentId) {

        List<NotificationResponse> matching =
            getNotifications(recipient)
                .stream()
                .filter(item -> item.getType() == type)
                .filter(item ->
                    appointmentId.equals(
                        item.getReferenceId()))
                .toList();

        assertEquals(
            1,
            matching.size(),
            "Expected exactly one notification");

        NotificationResponse response =
            matching.get(0);

        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            response.getReferenceType());

        assertEquals(
            appointmentId,
            response.getReferenceId());

        assertNotNull(response.getTitle());

        assertFalse(response.getTitle().isBlank());

        assertNotNull(response.getMessage());

        assertFalse(response.getMessage().isBlank());

        return response;
    }

    // ==========================================
    // TEST 1: APPOINTMENT CREATED
    // ==========================================

    @Test
    void shouldNotifyOwnerWhenAppointmentCreated() {

        AppointmentResponse appointment =
            createAppointment();

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());
    }

    // ==========================================
    // TEST 2: CREATED RECIPIENT ISOLATION
    // ==========================================

    @Test
    void shouldNotNotifyCustomerForAppointmentCreated() {

        AppointmentResponse appointment =
            createAppointment();

        assertEquals(
            0L,
            countNotifications(
                customer,
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId()));
    }

    // ==========================================
    // TEST 3: APPOINTMENT CONFIRMED
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenAppointmentConfirmed() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                futureStart);

        AppointmentResponse response =
            appointmentStatusService.confirmAppointment(
                appointment.getId(),
                owner.getEmail());

        assertEquals(
            AppointmentStatus.CONFIRMED,
            response.getStatus());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());
    }

    // ==========================================
    // TEST 4: APPOINTMENT REJECTED
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenAppointmentRejected() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                futureStart);

        AppointmentResponse response =
            appointmentStatusService.rejectAppointment(
                appointment.getId(),
                "Isletme musait degil",
                owner.getEmail());

        assertEquals(
            AppointmentStatus.REJECTED,
            response.getStatus());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_REJECTED,
            appointment.getId());
    }

    // ==========================================
    // TEST 5: CUSTOMER CANCELLATION
    // ==========================================

    @Test
    void shouldNotifyOwnerWhenCustomerCancels() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        AppointmentResponse response =
            appointmentStatusService.cancelByCustomer(
                appointment.getId(),
                "Musteri iptal etti",
                customer.getEmail());

        assertEquals(
            AppointmentStatus.CANCELLED,
            response.getStatus());

        assertNotification(
            owner,
            NotificationType
                .APPOINTMENT_CANCELLED_BY_CUSTOMER,
            appointment.getId());
    }

    // ==========================================
    // TEST 6: OWNER CANCELLATION
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenOwnerCancels() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        AppointmentResponse response =
            appointmentStatusService.cancelByOwner(
                appointment.getId(),
                "Isletme iptal etti",
                owner.getEmail());

        assertEquals(
            AppointmentStatus.CANCELLED,
            response.getStatus());

        assertNotification(
            customer,
            NotificationType
                .APPOINTMENT_CANCELLED_BY_OWNER,
            appointment.getId());
    }

    // ==========================================
    // TEST 7: APPOINTMENT STARTED
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenAppointmentStarts() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                    .minusMinutes(5));

        AppointmentResponse response =
            appointmentStatusService.startAppointment(
                appointment.getId(),
                owner.getEmail());

        assertEquals(
            AppointmentStatus.IN_PROGRESS,
            response.getStatus());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_STARTED,
            appointment.getId());
    }

    // ==========================================
    // TEST 8: APPOINTMENT COMPLETED
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenAppointmentCompleted() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.IN_PROGRESS,
                LocalDateTime.now(ZONE_ID)
                    .minusMinutes(20));

        AppointmentResponse response =
            appointmentStatusService.completeAppointment(
                appointment.getId(),
                owner.getEmail());

        assertEquals(
            AppointmentStatus.COMPLETED,
            response.getStatus());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_COMPLETED,
            appointment.getId());
    }

    // ==========================================
    // TEST 9: MANUAL NO SHOW
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenMarkedNoShow() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(2));

        AppointmentResponse response =
            appointmentStatusService.markNoShow(
                appointment.getId(),
                owner.getEmail());

        assertEquals(
            AppointmentStatus.NO_SHOW,
            response.getStatus());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());
    }

    // ==========================================
    // TEST 10: AUTO CANCEL CUSTOMER
    // ==========================================

    @Test
    void shouldNotifyCustomerWhenAutomaticallyCancelled() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(1));

        appointmentNotificationService
            .notifyAppointmentAutoCancelled(appointment);

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());
    }

    // ==========================================
    // TEST 11: AUTO CANCEL OWNER
    // ==========================================

    @Test
    void shouldNotifyOwnerWhenAutomaticallyCancelled() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(1));

        appointmentNotificationService
            .notifyAppointmentAutoCancelled(appointment);

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());
    }

    // ==========================================
    // TEST 12: AUTO NO SHOW NOTIFICATION
    // ==========================================

    @Test
    void shouldCreateAutomaticNoShowNotification() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.NO_SHOW,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(2));

        appointmentNotificationService
            .notifyAppointmentNoShow(appointment);

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());
    }

    // ==========================================
    // TEST 13: DUPLICATE NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateAppointmentNotifications() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        assertEquals(
            1L,
            countNotifications(
                customer,
                NotificationType.APPOINTMENT_CONFIRMED,
                appointment.getId()));
    }

    // ==========================================
    // TEST 14: REFERENCE TYPE
    // ==========================================

    @Test
    void shouldUseAppointmentReferenceType() {

        AppointmentResponse appointment =
            createAppointment();

        NotificationResponse notification =
            assertNotification(
                owner,
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId());

        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            notification.getReferenceType());
    }

    // ==========================================
    // TEST 15: REFERENCE ID
    // ==========================================

    @Test
    void shouldUseCorrectAppointmentReferenceId() {

        AppointmentResponse appointment =
            createAppointment();

        NotificationResponse notification =
            assertNotification(
                owner,
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId());

        assertEquals(
            appointment.getId(),
            notification.getReferenceId());
    }

    // ==========================================
    // TEST 16: NOTIFICATION CONTENT
    // ==========================================

    @Test
    void shouldCreateMeaningfulNotificationContent() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                futureStart);

        appointmentStatusService.confirmAppointment(
            appointment.getId(),
            owner.getEmail());

        NotificationResponse notification =
            assertNotification(
                customer,
                NotificationType.APPOINTMENT_CONFIRMED,
                appointment.getId());

        assertFalse(
            notification.getTitle().isBlank());

        assertFalse(
            notification.getMessage().isBlank());

        assertTrue(
            notification.getMessage()
                .contains(shop.getName()));

        assertNotNull(
            notification.getCreatedAt());
    }

    // ==========================================
    // TEST 17: DEFAULT UNREAD STATUS
    // ==========================================

    @Test
    void shouldCreateAppointmentNotificationAsUnread() {

        AppointmentResponse appointment =
            createAppointment();

        NotificationResponse notification =
            assertNotification(
                owner,
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertEquals(
            1L,
            notificationService
                .getUnreadCount(owner.getEmail())
                .getUnreadCount());
    }

    // ==========================================
    // TEST 18: UNRELATED USERS
    // ==========================================

    @Test
    void shouldNotNotifyUnrelatedUsers() {

        AppointmentResponse appointment =
            createAppointment();

        appointmentStatusService.confirmAppointment(
            appointment.getId(),
            owner.getEmail());

        assertTrue(
            getNotifications(otherCustomer).isEmpty());

        assertTrue(
            getNotifications(otherOwner).isEmpty());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());
    }

    // ==========================================
    // TEST 19: INVALID STATUS TRANSITION
    // ==========================================

    @Test
    void shouldNotNotifyWhenStatusTransitionIsInvalid() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.COMPLETED,
                futureStart);

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> appointmentStatusService
                    .confirmAppointment(
                        appointment.getId(),
                        owner.getEmail()));

        assertEquals(
            "INVALID_STATUS_TRANSITION",
            exception.getCode());

        assertTrue(
            getNotifications(customer).isEmpty());

        assertTrue(
            getNotifications(owner).isEmpty());
    }

    // ==========================================
    // TEST 20: UNAUTHORIZED OWNER
    // ==========================================

    @Test
    void shouldNotNotifyWhenOtherOwnerConfirms() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                futureStart);

        assertThrows(
            ResourceNotFoundException.class,
            () -> appointmentStatusService
                .confirmAppointment(
                    appointment.getId(),
                    otherOwner.getEmail()));

        assertTrue(
            getNotifications(customer).isEmpty());

        assertTrue(
            getNotifications(owner).isEmpty());

        assertTrue(
            getNotifications(otherOwner).isEmpty());
    }

    // ==========================================
    // TEST 21: UNAUTHORIZED CUSTOMER
    // ==========================================

    @Test
    void shouldNotNotifyWhenOtherCustomerCancels() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        assertThrows(
            ResourceNotFoundException.class,
            () -> appointmentStatusService
                .cancelByCustomer(
                    appointment.getId(),
                    "Yetkisiz iptal",
                    otherCustomer.getEmail()));

        assertTrue(
            getNotifications(customer).isEmpty());

        assertTrue(
            getNotifications(owner).isEmpty());

        assertTrue(
            getNotifications(otherCustomer).isEmpty());
    }

    // ==========================================
    // TEST 22: APPOINTMENT LIFECYCLE
    // ==========================================

    @Test
    void shouldCreateNotificationsDuringAppointmentLifecycle() {

        AppointmentResponse created =
            createAppointment();

        Long appointmentId =
            created.getId();

        assertEquals(
            AppointmentStatus.PENDING,
            created.getStatus());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointmentId);

        AppointmentResponse confirmed =
            appointmentStatusService.confirmAppointment(
                appointmentId,
                owner.getEmail());

        assertEquals(
            AppointmentStatus.CONFIRMED,
            confirmed.getStatus());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointmentId);

        AppointmentResponse cancelled =
            appointmentStatusService.cancelByCustomer(
                appointmentId,
                "Musteri vazgecti",
                customer.getEmail());

        assertEquals(
            AppointmentStatus.CANCELLED,
            cancelled.getStatus());

        assertNotification(
            owner,
            NotificationType
                .APPOINTMENT_CANCELLED_BY_CUSTOMER,
            appointmentId);

        assertEquals(
            2,
            getNotifications(owner).size());

        assertEquals(
            1,
            getNotifications(customer).size());
    }

    // ==========================================
    // TEST 23: TRANSACTION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackAppointmentAndNotificationTogether() {

        AppointmentResponse created =
            createAppointment();

        Long appointmentId =
            created.getId();

        Long ownerId =
            owner.getId();

        String deduplicationKey =
            "APPOINTMENT:"
            + appointmentId
            + ":APPOINTMENT_CREATED:USER:"
            + ownerId;

        assertTrue(
            appointmentRepository
                .existsById(appointmentId));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(
                    deduplicationKey));

        // Mevcut test transaction'ini geri al.

        TestTransaction.flagForRollback();

        TestTransaction.end();

        // Yeni transaction ile veritabanini kontrol et.

        TestTransaction.start();

        assertFalse(
            appointmentRepository
                .existsById(appointmentId));

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(
                    deduplicationKey));
    }
}