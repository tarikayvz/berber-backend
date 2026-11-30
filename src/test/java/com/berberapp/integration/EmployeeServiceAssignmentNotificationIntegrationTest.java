package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.NotificationRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeServiceAssignmentNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String ASSIGNMENT_URL =
            "/api/owner/employees/{employeeId}/services";

    private static final String REMOVE_URL =
            ASSIGNMENT_URL + "/{serviceId}";

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final NotificationType ASSIGNED =
            NotificationType.EMPLOYEE_SERVICE_ASSIGNED;

    private static final NotificationType REMOVED =
            NotificationType.EMPLOYEE_SERVICE_REMOVED;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User anotherOwner;

    private User customer;

    private User employeeAccount;

    private User secondEmployeeAccount;

    private User anotherEmployeeAccount;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private Employee secondEmployee;

    private Employee anotherEmployee;

    private BarberService service;

    private BarberService secondService;

    private BarberService anotherService;

    private String ownerToken;

    private String anotherOwnerToken;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Test Berber Sahibi",
                "BARBER_OWNER");

        anotherOwner = createUser(
                "Diger Berber Sahibi",
                "BARBER_OWNER");

        customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        employeeAccount = createUser(
                "Mehmet Yilmaz",
                "EMPLOYEE");

        secondEmployeeAccount = createUser(
                "Ahmet Kaya",
                "EMPLOYEE");

        anotherEmployeeAccount = createUser(
                "Ali Demir",
                "EMPLOYEE");

        shop = createShop(
                owner,
                "Elite Test Barber");

        anotherShop = createShop(
                anotherOwner,
                "Diger Test Barber");

        employee = createEmployee(
                shop,
                employeeAccount);

        secondEmployee = createEmployee(
                shop,
                secondEmployeeAccount);

        anotherEmployee = createEmployee(
                anotherShop,
                anotherEmployeeAccount);

        service = createService(
                shop,
                "Sac Kesimi");

        secondService = createService(
                shop,
                "Sakal Kesimi");

        anotherService = createService(
                anotherShop,
                "Cilt Bakimi");

        ownerToken =
                jwtService.generateToken(owner);

        anotherOwnerToken =
                jwtService.generateToken(anotherOwner);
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
                passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop(
            User shopOwner,
            String name) {

        BarberShop barberShop = new BarberShop();

        barberShop.setName(name);

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress(
                "Test Mahallesi No 10");

        barberShop.setPhone("05551234567");

        barberShop.setDescription(
                "Test berber isletmesi");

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

        newEmployee.setSpecialization(
                "Sac ve sakal");

        newEmployee.setDescription(
                "Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(barberShop);

        newEmployee.setUser(account);

        return employeeRepository
                .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================

    private BarberService createService(
            BarberShop barberShop,
            String name) {

        BarberService newService =
                new BarberService();

        newService.setName(name);

        newService.setDescription(
                "Test hizmeti");

        newService.setPrice(
                new BigDecimal("300.00"));

        newService.setDurationMinutes(30);

        newService.setActive(true);

        newService.setBarberShop(barberShop);

        return barberServiceRepository
                .saveAndFlush(newService);
    }

    // ==========================================
    // HELPER: CREATE ASSIGNMENT FIXTURE
    // ==========================================

    private EmployeeServiceAssignment createAssignment(
            Employee assignedEmployee,
            BarberService assignedService) {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(assignedEmployee);

        assignment.setService(assignedService);

        return assignmentRepository
                .saveAndFlush(assignment);
    }

    // ==========================================
    // HELPER: CREATE FUTURE APPOINTMENT
    // ==========================================

    private Appointment createFutureAppointment(
            Employee assignedEmployee,
            BarberService assignedService) {

        LocalDateTime startDateTime =
                LocalDateTime.now(ZONE_ID)
                        .plusDays(7)
                        .withHour(10)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

        Appointment appointment =
                new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(
                assignedEmployee.getBarberShop());

        appointment.setEmployee(
                assignedEmployee);

        appointment.setService(
                assignedService);

        appointment.setServiceName(
                assignedService.getName());

        appointment.setTotalPrice(
                assignedService.getPrice());

        appointment.setDurationMinutes(
                assignedService.getDurationMinutes());

        appointment.setStartDateTime(
                startDateTime);

        appointment.setEndDateTime(
                startDateTime.plusMinutes(
                        assignedService
                                .getDurationMinutes()));

        appointment.setStatus(
                AppointmentStatus.CONFIRMED);

        appointment.setCustomerNote(
                "Test randevusu");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    // ==========================================
    // HELPER: REQUEST DATA
    // ==========================================

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String assignmentJson(Long serviceId) {

        return """
                {
                    "serviceId": %s
                }
                """.formatted(serviceId);
    }

    // ==========================================
    // HELPER: ASSIGNMENT EXISTS
    // ==========================================

    private boolean assignmentExists(
            Employee assignedEmployee,
            BarberService assignedService) {

        return assignmentRepository
                .existsByEmployeeIdAndServiceId(
                        assignedEmployee.getId(),
                        assignedService.getId());
    }

    // ==========================================
    // HELPER: ASSIGN SERVICE VIA API
    // ==========================================

    private EmployeeServiceAssignment assignViaApi(
            Employee assignedEmployee,
            BarberService assignedService)
            throws Exception {

        mockMvc.perform(post(
                ASSIGNMENT_URL,
                assignedEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        assignmentJson(
                                assignedService.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id")
                        .isNumber())
                .andExpect(jsonPath("$.employeeId")
                        .value(
                            assignedEmployee
                                    .getId()
                                    .intValue()))
                .andExpect(jsonPath("$.serviceId")
                        .value(
                            assignedService
                                    .getId()
                                    .intValue()))
                .andExpect(jsonPath("$.serviceName")
                        .value(
                            assignedService.getName()));

        assertTrue(
                assignmentExists(
                        assignedEmployee,
                        assignedService));

        return assignmentRepository
                .findByEmployeeIdAndServiceId(
                        assignedEmployee.getId(),
                        assignedService.getId())
                .orElseThrow();
    }

    // ==========================================
    // HELPER: REMOVE SERVICE VIA API
    // ==========================================

    private void removeViaApi(
            Employee assignedEmployee,
            BarberService assignedService)
            throws Exception {

        mockMvc.perform(delete(
                REMOVE_URL,
                assignedEmployee.getId(),
                assignedService.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNoContent());

        assertFalse(
                assignmentExists(
                        assignedEmployee,
                        assignedService));

        assertTrue(
                employeeRepository.existsById(
                        assignedEmployee.getId()));

        assertTrue(
                barberServiceRepository.existsById(
                        assignedService.getId()));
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
    // HELPER: GET SERVICE NOTIFICATIONS
    // ==========================================

    private List<NotificationResponse>
            getServiceNotifications(User recipient) {

        return getNotifications(recipient)
                .stream()
                .filter(notification ->
                        notification.getType() == ASSIGNED
                        ||
                        notification.getType() == REMOVED)
                .toList();
    }

    // ==========================================
    // HELPER: RECIPIENT ISOLATION
    // ==========================================

    private void assertOtherRecipientsHaveNoNotifications() {

        assertTrue(
                getNotifications(owner).isEmpty());

        assertTrue(
                getNotifications(anotherOwner)
                        .isEmpty());

        assertTrue(
                getNotifications(customer).isEmpty());

        assertTrue(
                getNotifications(secondEmployeeAccount)
                        .isEmpty());

        assertTrue(
                getNotifications(anotherEmployeeAccount)
                        .isEmpty());
    }

    // ==========================================
    // HELPER: ASSERT NOTIFICATION CONTENT
    // ==========================================

    private void assertNotificationContent(
            NotificationResponse notification,
            NotificationType expectedType,
            BarberService expectedService) {

        assertEquals(
                expectedType,
                notification.getType());

        assertEquals(
                NotificationReferenceType.BARBER_SERVICE,
                notification.getReferenceType());

        assertEquals(
                expectedService.getId(),
                notification.getReferenceId());

        assertNotNull(notification.getTitle());

        assertFalse(
                notification.getTitle().isBlank());

        assertNotNull(notification.getMessage());

        assertFalse(
                notification.getMessage().isBlank());

        assertTrue(
                notification.getMessage()
                        .contains(
                            expectedService.getName()));

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertNotNull(notification.getCreatedAt());
    }

    // ==========================================
    // HELPER: ASSERT SINGLE NOTIFICATION
    // ==========================================

    private NotificationResponse assertSingleNotification(
            NotificationType expectedType,
            BarberService expectedService) {

        List<NotificationResponse> notifications =
                getServiceNotifications(
                        employeeAccount);

        assertEquals(
                1,
                notifications.size());

        NotificationResponse notification =
                notifications.get(0);

        assertNotificationContent(
                notification,
                expectedType,
                expectedService);

        assertEquals(
                1L,
                notificationService
                        .getUnreadCount(
                                employeeAccount.getEmail())
                        .getUnreadCount());

        assertOtherRecipientsHaveNoNotifications();

        return notification;
    }

    // ==========================================
    // HELPER: ASSERT NO NOTIFICATION
    // ==========================================

    private void assertNoNotification() {

        assertTrue(
                getServiceNotifications(
                        employeeAccount)
                        .isEmpty());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 1
    // ASSIGN SERVICE
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenServiceAssigned()
            throws Exception {

        EmployeeServiceAssignment assignment =
                assignViaApi(
                        employee,
                        service);

        assertNotNull(assignment.getId());

        assertSingleNotification(
                ASSIGNED,
                service);
    }

    // ==========================================
    // TEST 2
    // REMOVE SERVICE
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenServiceRemoved()
            throws Exception {

        EmployeeServiceAssignment assignment =
                createAssignment(
                        employee,
                        service);

        Long assignmentId = assignment.getId();

        removeViaApi(
                employee,
                service);

        assertFalse(
                assignmentRepository
                        .existsById(assignmentId));

        assertSingleNotification(
                REMOVED,
                service);
    }

    // ==========================================
    // TEST 3
    // DUPLICATE ASSIGNMENT
    // ==========================================

    @Test
    void shouldNotCreateDuplicateAssignmentNotification()
            throws Exception {

        assignViaApi(
                employee,
                service);

        NotificationResponse first =
                assertSingleNotification(
                        ASSIGNED,
                        service);

        mockMvc.perform(post(
                ASSIGNMENT_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        assignmentJson(service.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value(
                            "ASSIGNMENT_ALREADY_EXISTS"));

        NotificationResponse remaining =
                assertSingleNotification(
                        ASSIGNED,
                        service);

        assertEquals(
                first.getId(),
                remaining.getId());

        assertEquals(
                1,
                assignmentRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // TEST 4
    // REMOVE AND REASSIGN SERVICE
    // ==========================================

    @Test
    void shouldCreateNewNotificationWhenServiceReassigned()
            throws Exception {

        assignViaApi(
                employee,
                service);

        NotificationResponse first =
                assertSingleNotification(
                        ASSIGNED,
                        service);

        removeViaApi(
                employee,
                service);

        List<NotificationResponse> afterRemoval =
                getServiceNotifications(
                        employeeAccount);

        assertEquals(
                2,
                afterRemoval.size());

        NotificationResponse removal =
                afterRemoval.stream()
                        .filter(notification ->
                                notification.getType()
                                        == REMOVED)
                        .findFirst()
                        .orElseThrow();

        assertNotificationContent(
                removal,
                REMOVED,
                service);

        assignViaApi(
                employee,
                service);

        List<NotificationResponse> notifications =
                getServiceNotifications(
                        employeeAccount);

        assertEquals(
                3,
                notifications.size());

        List<NotificationResponse> assignedNotifications =
                notifications.stream()
                        .filter(notification ->
                                notification.getType()
                                        == ASSIGNED)
                        .toList();

        assertEquals(
                2,
                assignedNotifications.size());

        assertEquals(
                1L,
                notifications.stream()
                        .filter(notification ->
                                notification.getType()
                                        == REMOVED)
                        .count());

        assertNotEquals(
                assignedNotifications.get(0).getId(),
                assignedNotifications.get(1).getId());

        assertTrue(
                assignedNotifications.stream()
                        .anyMatch(notification ->
                                notification.getId()
                                        .equals(first.getId())));

        for (NotificationResponse notification
                : assignedNotifications) {

            assertNotificationContent(
                    notification,
                    ASSIGNED,
                    service);
        }

        assertEquals(
                3L,
                notificationService
                        .getUnreadCount(
                                employeeAccount.getEmail())
                        .getUnreadCount());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 5
    // MULTIPLE DIFFERENT SERVICES
    // ==========================================

    @Test
    void shouldNotifySeparatelyForDifferentServices()
            throws Exception {

        assignViaApi(
                employee,
                service);

        assignViaApi(
                employee,
                secondService);

        List<NotificationResponse> notifications =
                getServiceNotifications(
                        employeeAccount);

        assertEquals(
                2,
                notifications.size());

        NotificationResponse first =
                notifications.stream()
                        .filter(notification ->
                                service.getId().equals(
                                        notification
                                            .getReferenceId()))
                        .findFirst()
                        .orElseThrow();

        NotificationResponse second =
                notifications.stream()
                        .filter(notification ->
                                secondService.getId().equals(
                                        notification
                                            .getReferenceId()))
                        .findFirst()
                        .orElseThrow();

        assertNotificationContent(
                first,
                ASSIGNED,
                service);

        assertNotificationContent(
                second,
                ASSIGNED,
                secondService);

        assertNotEquals(
                first.getId(),
                second.getId());

        assertEquals(
                2,
                assignmentRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 6
    // EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWithoutAccount()
            throws Exception {

        employee.setUser(null);

        employeeRepository.saveAndFlush(employee);

        assignViaApi(
                employee,
                service);

        assertTrue(
                assignmentExists(
                        employee,
                        service));

        assertNoNotification();
    }

    // ==========================================
    // TEST 7
    // INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyInactiveEmployeeAccount()
            throws Exception {

        employeeAccount.setActive(false);

        userRepository.saveAndFlush(
                employeeAccount);

        long notificationCountBefore =
                notificationRepository.count();

        assignViaApi(
                employee,
                service);

        assertTrue(
                assignmentExists(
                        employee,
                        service));

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 8
    // INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldNotNotifyWhenInactiveEmployeeAssignmentRejected()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        long notificationCountBefore =
                notificationRepository.count();

        mockMvc.perform(post(
                ASSIGNMENT_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        assignmentJson(service.getId())))
                .andExpect(status().isBadRequest());

        assertFalse(
                assignmentExists(
                        employee,
                        service));

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 9
    // INACTIVE SERVICE
    // ==========================================

    @Test
    void shouldNotNotifyWhenInactiveServiceAssignmentRejected()
            throws Exception {

        service.setActive(false);

        barberServiceRepository.saveAndFlush(service);

        mockMvc.perform(post(
                ASSIGNMENT_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        assignmentJson(service.getId())))
                .andExpect(status().isBadRequest());

        assertFalse(
                assignmentExists(
                        employee,
                        service));

        assertNoNotification();
    }

    // ==========================================
    // TEST 10
    // ANOTHER SHOP SERVICE
    // ==========================================

    @Test
    void shouldNotNotifyWhenAnotherShopServiceRejected()
            throws Exception {

        mockMvc.perform(post(
                ASSIGNMENT_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        assignmentJson(
                                anotherService.getId())))
                .andExpect(status().isNotFound());

        assertFalse(
                assignmentExists(
                        employee,
                        anotherService));

        assertNoNotification();
    }

    // ==========================================
    // TEST 11
    // UNAUTHORIZED OWNER
    // ==========================================

    @Test
    void shouldNotNotifyWhenAnotherOwnerAssignsService()
            throws Exception {

        mockMvc.perform(post(
                ASSIGNMENT_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(anotherOwnerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        assignmentJson(service.getId())))
                .andExpect(status().isNotFound());

        assertFalse(
                assignmentExists(
                        employee,
                        service));

        assertNoNotification();
    }

    // ==========================================
    // TEST 12
    // REMOVE UNKNOWN ASSIGNMENT
    // ==========================================

    @Test
    void shouldNotNotifyWhenUnknownAssignmentRemovalRejected()
            throws Exception {

        mockMvc.perform(delete(
                REMOVE_URL,
                employee.getId(),
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("ASSIGNMENT_NOT_FOUND"));

        assertFalse(
                assignmentExists(
                        employee,
                        service));

        assertNoNotification();
    }

    // ==========================================
    // TEST 13
    // ACTIVE APPOINTMENT CONFLICT
    // ==========================================

    @Test
    void shouldNotNotifyWhenActiveAppointmentPreventsRemoval()
            throws Exception {

        createAssignment(
                employee,
                service);

        Appointment appointment =
                createFutureAppointment(
                        employee,
                        service);

        mockMvc.perform(delete(
                REMOVE_URL,
                employee.getId(),
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value(
                            "ACTIVE_APPOINTMENTS_EXIST"));

        assertTrue(
                assignmentExists(
                        employee,
                        service));

        Appointment unchanged =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                unchanged.getStatus());

        assertNoNotification();
    }

    // ==========================================
    // TEST 14
    // RECIPIENT AND CONTENT PRIVACY
    // ==========================================

    @Test
    void shouldProtectNotificationRecipientAndPrivateData()
            throws Exception {

        String privateDescription =
                "PRIVATE_SERVICE_DESCRIPTION_123";

        service.setDescription(privateDescription);

        barberServiceRepository.saveAndFlush(service);

        // Ayni isletmedeki ikinci calisan da
        // bu hizmeti verebiliyor.

        createAssignment(
                secondEmployee,
                service);

        assignViaApi(
                employee,
                service);

        NotificationResponse notification =
                assertSingleNotification(
                        ASSIGNED,
                        service);

        assertFalse(
                notification.getTitle()
                        .contains(privateDescription));

        assertFalse(
                notification.getMessage()
                        .contains(privateDescription));

        assertFalse(
                notification.getMessage()
                        .contains(employeeAccount.getEmail()));

        assertFalse(
                notification.getMessage()
                        .contains(employeeAccount.getPhone()));

        assertFalse(
                notification.getMessage()
                        .contains(employeeAccount.getPassword()));

        assertFalse(
                notification.getMessage()
                        .contains(owner.getEmail()));

        assertTrue(
                getNotifications(secondEmployeeAccount)
                        .isEmpty());

        assertTrue(
                getNotifications(anotherEmployeeAccount)
                        .isEmpty());

        assertTrue(
                getNotifications(customer)
                        .isEmpty());

        assertTrue(
                assignmentExists(
                        secondEmployee,
                        service));
    }

    // ==========================================
    // TEST 15
    // TRANSACTION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackAssignmentAndNotificationTogether()
            throws Exception {

        EmployeeServiceAssignment assignment =
                assignViaApi(
                        employee,
                        service);

        NotificationResponse notification =
                assertSingleNotification(
                        ASSIGNED,
                        service);

        Long assignmentId =
                assignment.getId();

        Long notificationId =
                notification.getId();

        assertTrue(
                assignmentRepository
                        .existsById(assignmentId));

        assertTrue(
                notificationRepository
                        .existsById(notificationId));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        assertFalse(
                assignmentRepository
                        .existsById(assignmentId));

        assertFalse(
                notificationRepository
                        .existsById(notificationId));
    }
}