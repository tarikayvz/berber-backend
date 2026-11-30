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

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.AppointmentService;
import com.berberapp.service.AppointmentStatusService;
import com.berberapp.service.AppointmentNotificationService;
import com.berberapp.service.NotificationService;

@Transactional
class EmployeeAppointmentNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentStatusService
        appointmentStatusService;

    @Autowired
    private AppointmentNotificationService
        appointmentNotificationService;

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

    private User employeeAccount;

    private User otherEmployeeAccount;

    private BarberShop shop;

    private Employee employee;

    private Employee otherEmployee;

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

        employeeAccount = createUser(
            "Test Employee",
            "EMPLOYEE");

        otherEmployeeAccount = createUser(
            "Other Employee",
            "EMPLOYEE");

        shop = createShop(owner);

        employee = createEmployee(
            shop,
            employeeAccount);

        otherEmployee = createEmployee(
            shop,
            otherEmployeeAccount);

        service = createBarberService(shop);

        createAssignment(employee, service);

        createAssignment(otherEmployee, service);

        LocalDate futureDate =
            LocalDate.now(ZONE_ID).plusDays(7);

        futureStart =
            futureDate.atTime(10, 0);

        createWorkingHours(
            employee,
            futureDate.getDayOfWeek());

        createWorkingHours(
            otherEmployee,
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
            passwordEncoder.encode(
                "TestPassword123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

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

        barberShop.setAddress(
            "Test Mahallesi No 10");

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
            BarberShop barberShop,
            User account) {

        Employee newEmployee = new Employee();

        newEmployee.setName(account.getName());

        newEmployee.setPhone(account.getPhone());

        newEmployee.setSpecialization("Sac kesimi");

        newEmployee.setDescription("Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(barberShop);

        newEmployee.setUser(account);

        return employeeRepository
            .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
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
    // HELPER: GET PRINCIPAL
    // ==========================================

    private AuthenticatedUserPrincipal principal(
            User account) {

        return new AuthenticatedUserPrincipal(
            account.getId(),
            account.getEmail(),
            account.getRole(),
            account.getTokenVersion());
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

        assertNotNull(response.getCreatedAt());

        return response;
    }

    // ==========================================
    // HELPER: ASSERT EMPLOYEE NOTIFICATION
    // ==========================================

    private NotificationResponse assertEmployeeNotification(
            NotificationType type,
            Long appointmentId) {

        return assertNotification(
            employeeAccount,
            type,
            appointmentId);
    }

    // ==========================================
    // HELPER: ASSERT NO EMPLOYEE NOTIFICATION
    // ==========================================

    private void assertNoEmployeeNotification(
            NotificationType type,
            Long appointmentId) {

        assertEquals(
            0L,
            countNotifications(
                employeeAccount,
                type,
                appointmentId));
    }

    // ==========================================
    // HELPER: DEDUPLICATION KEY
    // ==========================================

    private String notificationKey(
            Long appointmentId,
            NotificationType type,
            Long recipientId) {

        return "APPOINTMENT:"
            + appointmentId
            + ":"
            + type.name()
            + ":USER:"
            + recipientId;
    }

    // ==========================================
    // TEST 1: APPOINTMENT CREATED
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenAppointmentCreated() {

        AppointmentResponse appointment =
            createAppointment();

        assertEquals(
            AppointmentStatus.PENDING,
            appointment.getStatus());

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());

        assertEquals(
            0L,
            countNotifications(
                customer,
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId()));
    }

    // ==========================================
    // TEST 2: APPOINTMENT CONFIRMED
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenAppointmentConfirmed() {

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

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());
    }

    // ==========================================
    // TEST 3: APPOINTMENT REJECTED
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenAppointmentRejected() {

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

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_REJECTED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_REJECTED,
            appointment.getId());
    }

    // ==========================================
    // TEST 4: CUSTOMER CANCELLATION
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenCustomerCancels() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        AppointmentResponse response =
            appointmentStatusService.cancelByCustomer(
                appointment.getId(),
                "Musteri vazgecti",
                customer.getEmail());

        assertEquals(
            AppointmentStatus.CANCELLED,
            response.getStatus());

        assertEmployeeNotification(
            NotificationType
                .APPOINTMENT_CANCELLED_BY_CUSTOMER,
            appointment.getId());

        assertNotification(
            owner,
            NotificationType
                .APPOINTMENT_CANCELLED_BY_CUSTOMER,
            appointment.getId());
    }

    // ==========================================
    // TEST 5: OWNER CANCELLATION
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenOwnerCancels() {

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

        assertEmployeeNotification(
            NotificationType
                .APPOINTMENT_CANCELLED_BY_OWNER,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType
                .APPOINTMENT_CANCELLED_BY_OWNER,
            appointment.getId());
    }

    // ==========================================
    // TEST 6: AUTO CANCEL NOTIFICATION
    // ==========================================

    @Test
    void shouldNotifyEmployeeOnAutomaticCancellationEvent() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CANCELLED,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(1));

        appointmentNotificationService
            .notifyAppointmentAutoCancelled(appointment);

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());
    }

    // ==========================================
    // TEST 7: OWNER NO SHOW
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenOwnerMarksNoShow() {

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

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());
    }

    // ==========================================
    // TEST 8: AUTO NO SHOW NOTIFICATION
    // ==========================================

    @Test
    void shouldNotifyEmployeeOnAutomaticNoShowEvent() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.NO_SHOW,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(2));

        appointmentNotificationService
            .notifyAppointmentNoShow(appointment);

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());
    }

    // ==========================================
    // TEST 9: EMPLOYEE NO SHOW
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWhenMarkingOwnNoShow() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(2));

        var response =
            appointmentStatusService.markNoShowByEmployee(
                appointment.getId(),
                principal(employeeAccount));

        assertEquals(
            AppointmentStatus.NO_SHOW,
            response.getStatus());

        assertNoEmployeeNotification(
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_NO_SHOW,
            appointment.getId());
    }

    // ==========================================
    // TEST 10: OWNER STARTS APPOINTMENT
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWhenOwnerStartsAppointment() {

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

        assertNoEmployeeNotification(
            NotificationType.APPOINTMENT_STARTED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_STARTED,
            appointment.getId());
    }

    // ==========================================
    // TEST 11: EMPLOYEE STARTS APPOINTMENT
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWhenStartingOwnAppointment() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                    .minusMinutes(5));

        var response =
            appointmentStatusService.startByEmployee(
                appointment.getId(),
                principal(employeeAccount));

        assertEquals(
            AppointmentStatus.IN_PROGRESS,
            response.getStatus());

        assertNoEmployeeNotification(
            NotificationType.APPOINTMENT_STARTED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_STARTED,
            appointment.getId());
    }

    // ==========================================
    // TEST 12: APPOINTMENT COMPLETED
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWhenAppointmentCompleted() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.IN_PROGRESS,
                LocalDateTime.now(ZONE_ID)
                    .minusMinutes(20));

        var response =
            appointmentStatusService.completeByEmployee(
                appointment.getId(),
                principal(employeeAccount));

        assertEquals(
            AppointmentStatus.COMPLETED,
            response.getStatus());

        assertNoEmployeeNotification(
            NotificationType.APPOINTMENT_COMPLETED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_COMPLETED,
            appointment.getId());
    }

    // ==========================================
    // TEST 13: EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldSkipEmployeeNotificationWithoutLinkedAccount() {

        employee.setUser(null);

        employeeRepository.saveAndFlush(employee);

        AppointmentResponse appointment =
            createAppointment();

        assertNoEmployeeNotification(
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());
    }

    // ==========================================
    // TEST 14: INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipNotificationForInactiveEmployee() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        assertNoEmployeeNotification(
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());
    }

    // ==========================================
    // TEST 15: INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldSkipNotificationForInactiveEmployeeAccount() {

        employeeAccount.setActive(false);

        userRepository.saveAndFlush(employeeAccount);

        AppointmentResponse appointment =
            createAppointment();

        String key = notificationKey(
            appointment.getId(),
            NotificationType.APPOINTMENT_CREATED,
            employeeAccount.getId());

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(key));

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());
    }

    // ==========================================
    // TEST 16: INVALID ACCOUNT ROLE
    // ==========================================

    @Test
    void shouldSkipNotificationForInvalidEmployeeAccountRole() {

        employeeAccount.setRole("CUSTOMER");

        userRepository.saveAndFlush(employeeAccount);

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        String key = notificationKey(
            appointment.getId(),
            NotificationType.APPOINTMENT_CONFIRMED,
            employeeAccount.getId());

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(key));

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());
    }

    // ==========================================
    // TEST 17: PASSWORD CHANGE REQUIRED
    // ==========================================

    @Test
    void shouldCreateNotificationWhenPasswordChangeRequired() {

        employeeAccount.setPasswordChangeRequired(true);

        userRepository.saveAndFlush(employeeAccount);

        AppointmentResponse appointment =
            createAppointment();

        String key = notificationKey(
            appointment.getId(),
            NotificationType.APPOINTMENT_CREATED,
            employeeAccount.getId());

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(key));

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());
    }

    // ==========================================
    // TEST 18: INVALID STATUS TRANSITION
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeForInvalidStatusTransition() {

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
            getNotifications(employeeAccount).isEmpty());

        assertTrue(
            getNotifications(customer).isEmpty());

        assertTrue(
            getNotifications(owner).isEmpty());
    }

    // ==========================================
    // TEST 19: UNAUTHORIZED OWNER
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWhenOtherOwnerConfirms() {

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
            getNotifications(employeeAccount).isEmpty());

        assertTrue(
            getNotifications(customer).isEmpty());

        assertTrue(
            getNotifications(otherOwner).isEmpty());
    }

    // ==========================================
    // TEST 20: UNAUTHORIZED EMPLOYEE
    // ==========================================

    @Test
    void shouldNotNotifyWhenOtherEmployeeMarksNoShow() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(2));

        assertThrows(
            ResourceNotFoundException.class,
            () -> appointmentStatusService
                .markNoShowByEmployee(
                    appointment.getId(),
                    principal(otherEmployeeAccount)));

        assertTrue(
            getNotifications(employeeAccount).isEmpty());

        assertTrue(
            getNotifications(otherEmployeeAccount).isEmpty());

        assertTrue(
            getNotifications(customer).isEmpty());
    }

    // ==========================================
    // TEST 21: DUPLICATE CREATED NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateEmployeeCreatedNotifications() {

        AppointmentResponse response =
            createAppointment();

        Appointment appointment =
            appointmentRepository
                .findById(response.getId())
                .orElseThrow();

        appointmentNotificationService
            .notifyAppointmentCreated(appointment);

        appointmentNotificationService
            .notifyAppointmentCreated(appointment);

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_CREATED,
            appointment.getId());
    }

    // ==========================================
    // TEST 22: DUPLICATE CONFIRMED NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateEmployeeConfirmedNotifications() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CONFIRMED,
                futureStart);

        for (int i = 0; i < 3; i++) {

            appointmentNotificationService
                .notifyAppointmentConfirmed(appointment);
        }

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_CONFIRMED,
            appointment.getId());
    }

    // ==========================================
    // TEST 23: DUPLICATE AUTO CANCEL
    // ==========================================

    @Test
    void shouldPreventDuplicateEmployeeAutoCancelNotifications() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.CANCELLED,
                LocalDateTime.now(ZONE_ID)
                    .minusHours(1));

        for (int i = 0; i < 3; i++) {

            appointmentNotificationService
                .notifyAppointmentAutoCancelled(appointment);
        }

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());

        assertNotification(
            customer,
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());

        assertNotification(
            owner,
            NotificationType.APPOINTMENT_AUTO_CANCELLED,
            appointment.getId());
    }

    // ==========================================
    // TEST 24: NOTIFICATION REFERENCE
    // ==========================================

    @Test
    void shouldUseCorrectEmployeeNotificationReference() {

        AppointmentResponse appointment =
            createAppointment();

        NotificationResponse notification =
            assertEmployeeNotification(
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId());

        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            notification.getReferenceType());

        assertEquals(
            appointment.getId(),
            notification.getReferenceId());

        String key = notificationKey(
            appointment.getId(),
            NotificationType.APPOINTMENT_CREATED,
            employeeAccount.getId());

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(key));
    }

    // ==========================================
    // TEST 25: NOTIFICATION CONTENT
    // ==========================================

    @Test
    void shouldCreateMeaningfulEmployeeNotificationContent() {

        AppointmentResponse appointment =
            createAppointment();

        NotificationResponse notification =
            assertEmployeeNotification(
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId());

        assertTrue(
            notification.getMessage()
                .contains(service.getName()));

        assertFalse(
            notification.getTitle().isBlank());

        assertFalse(
            notification.getMessage().isBlank());

        assertNotNull(
            notification.getCreatedAt());
    }

    // ==========================================
    // TEST 26: UNREAD NOTIFICATION
    // ==========================================

    @Test
    void shouldCreateEmployeeNotificationAsUnread() {

        AppointmentResponse appointment =
            createAppointment();

        NotificationResponse notification =
            assertEmployeeNotification(
                NotificationType.APPOINTMENT_CREATED,
                appointment.getId());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertEquals(
            1L,
            notificationService
                .getUnreadCount(employeeAccount.getEmail())
                .getUnreadCount());
    }

    // ==========================================
    // TEST 27: APPOINTMENT LIFECYCLE
    // ==========================================

    @Test
    void shouldNotifyEmployeeDuringAppointmentLifecycle() {

        AppointmentResponse created =
            createAppointment();

        Long appointmentId = created.getId();

        assertEmployeeNotification(
            NotificationType.APPOINTMENT_CREATED,
            appointmentId);

        appointmentStatusService.confirmAppointment(
            appointmentId,
            owner.getEmail());

        assertEmployeeNotification(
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

        assertEmployeeNotification(
            NotificationType
                .APPOINTMENT_CANCELLED_BY_CUSTOMER,
            appointmentId);

        assertEquals(
            3,
            getNotifications(employeeAccount).size());

        assertEquals(
            2,
            getNotifications(owner).size());

        assertEquals(
            1,
            getNotifications(customer).size());
    }

    // ==========================================
    // TEST 28: RECIPIENT ISOLATION
    // ==========================================

    @Test
    void shouldNotifyOnlyAssignedEmployee() {

        AppointmentResponse appointment =
            createAppointment();

        appointmentStatusService.confirmAppointment(
            appointment.getId(),
            owner.getEmail());

        appointmentStatusService.cancelByOwner(
            appointment.getId(),
            "Isletme iptal etti",
            owner.getEmail());

        assertEquals(
            3,
            getNotifications(employeeAccount).size());

        assertTrue(
            getNotifications(otherEmployeeAccount)
                .isEmpty());

        assertTrue(
            getNotifications(otherCustomer)
                .isEmpty());

        assertTrue(
            getNotifications(otherOwner)
                .isEmpty());
    }

    // ==========================================
    // TEST 29: CREATION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackAppointmentAndEmployeeNotificationTogether() {

        AppointmentResponse appointment =
            createAppointment();

        Long appointmentId =
            appointment.getId();

        String employeeKey = notificationKey(
            appointmentId,
            NotificationType.APPOINTMENT_CREATED,
            employeeAccount.getId());

        String ownerKey = notificationKey(
            appointmentId,
            NotificationType.APPOINTMENT_CREATED,
            owner.getId());

        assertTrue(
            appointmentRepository
                .existsById(appointmentId));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(employeeKey));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(ownerKey));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        assertFalse(
            appointmentRepository
                .existsById(appointmentId));

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(employeeKey));

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(ownerKey));
    }

    // ==========================================
    // TEST 30: CONFIRMATION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackConfirmationNotificationsTogether() {

        Appointment appointment =
            createAppointmentFixture(
                AppointmentStatus.PENDING,
                futureStart);

        Long appointmentId = appointment.getId();

        appointmentStatusService.confirmAppointment(
            appointmentId,
            owner.getEmail());

        String employeeKey = notificationKey(
            appointmentId,
            NotificationType.APPOINTMENT_CONFIRMED,
            employeeAccount.getId());

        String customerKey = notificationKey(
            appointmentId,
            NotificationType.APPOINTMENT_CONFIRMED,
            customer.getId());

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(employeeKey));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(customerKey));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(employeeKey));

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(customerKey));

        assertFalse(
            appointmentRepository
                .existsById(appointmentId));
    }
}