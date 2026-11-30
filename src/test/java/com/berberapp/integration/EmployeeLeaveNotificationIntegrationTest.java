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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.LeaveType;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.NotificationRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeLeaveNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String LEAVE_URL =
            "/api/owner/employees/{employeeId}/leaves";

    private static final String LEAVE_UPDATE_URL =
            LEAVE_URL + "/{leaveId}";

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final String ORIGINAL_REASON =
            "Test izin kaydi";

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
    private EmployeeLeaveRepository leaveRepository;

    @Autowired
    private EmployeeServiceAssignmentRepository assignmentRepository;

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

    private User anotherEmployeeAccount;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private Employee anotherEmployee;

    private BarberService service;

    private String ownerToken;

    private String anotherOwnerToken;

    private LocalDateTime futureStart;

    private LocalDateTime futureEnd;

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

        anotherEmployee = createEmployee(
                anotherShop,
                anotherEmployeeAccount);

        service = createService(shop);

        createAssignment(employee, service);

        ownerToken =
                jwtService.generateToken(owner);

        anotherOwnerToken =
                jwtService.generateToken(anotherOwner);

        futureStart = LocalDateTime.now(ZONE_ID)
                .plusDays(7)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        futureEnd = futureStart.plusHours(2);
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
                "Test isletmesi");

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
            BarberShop barberShop) {

        BarberService newService =
                new BarberService();

        newService.setName("Sac Kesimi");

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
    // HELPER: CREATE LEAVE FIXTURE
    // ==========================================

    private EmployeeLeave createLeaveFixture(
            Employee assignedEmployee,
            LeaveType leaveType,
            LocalDateTime start,
            LocalDateTime end) {

        EmployeeLeave leave = new EmployeeLeave();

        leave.setEmployee(assignedEmployee);

        leave.setLeaveType(leaveType);

        leave.setStartDateTime(start);

        leave.setEndDateTime(end);

        leave.setReason(ORIGINAL_REASON);

        return leaveRepository.saveAndFlush(leave);
    }

    // ==========================================
    // HELPER: CREATE DEFAULT LEAVE
    // ==========================================

    private EmployeeLeave createDefaultLeave() {

        return createLeaveFixture(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT
    // ==========================================

    private Appointment createAppointment(
            LocalDateTime start) {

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

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(
                start.plusMinutes(
                        service.getDurationMinutes()));

        appointment.setStatus(
                AppointmentStatus.CONFIRMED);

        appointment.setCustomerNote(
                "Test randevusu");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    // ==========================================
    // HELPER: JSON
    // ==========================================

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String jsonString(Object value) {

        return value == null
                ? "null"
                : "\"" + value + "\"";
    }

    private String leaveJson(
            LeaveType leaveType,
            LocalDateTime start,
            LocalDateTime end,
            String reason) {

        return """
                {
                    "leaveType": %s,
                    "startDateTime": %s,
                    "endDateTime": %s,
                    "reason": %s
                }
                """.formatted(
                        jsonString(leaveType),
                        jsonString(start),
                        jsonString(end),
                        jsonString(reason));
    }

    private String validLeaveJson() {

        return leaveJson(
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd,
                ORIGINAL_REASON);
    }

    // ==========================================
    // HELPER: GET LEAVE
    // ==========================================

    private EmployeeLeave getLeave(Long leaveId) {

        return leaveRepository
                .findById(leaveId)
                .orElseThrow();
    }

    // ==========================================
    // HELPER: CREATE LEAVE VIA API
    // ==========================================

    private EmployeeLeave createLeaveViaApi(
            LeaveType leaveType,
            LocalDateTime start,
            LocalDateTime end,
            String reason)
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        leaveJson(
                                leaveType,
                                start,
                                end,
                                reason)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id")
                        .isNumber())
                .andExpect(jsonPath("$.employeeId")
                        .value(
                            employee.getId().intValue()))
                .andExpect(jsonPath("$.leaveType")
                        .value(leaveType.name()));

        List<EmployeeLeave> leaves =
                leaveRepository.findByEmployeeId(
                        employee.getId());

        assertEquals(1, leaves.size());

        EmployeeLeave saved = leaves.get(0);

        assertEquals(
                leaveType,
                saved.getLeaveType());

        assertEquals(
                start,
                saved.getStartDateTime());

        assertEquals(
                end,
                saved.getEndDateTime());

        assertEquals(
                reason == null ? null : reason.trim(),
                saved.getReason());

        return saved;
    }

    // ==========================================
    // HELPER: UPDATE LEAVE VIA API
    // ==========================================

    private EmployeeLeave updateLeaveViaApi(
            Long leaveId,
            LeaveType leaveType,
            LocalDateTime start,
            LocalDateTime end,
            String reason)
            throws Exception {

        mockMvc.perform(put(
                LEAVE_UPDATE_URL,
                employee.getId(),
                leaveId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        leaveJson(
                                leaveType,
                                start,
                                end,
                                reason)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(leaveId.intValue()))
                .andExpect(jsonPath("$.leaveType")
                        .value(leaveType.name()));

        EmployeeLeave updated =
                getLeave(leaveId);

        assertEquals(
                leaveType,
                updated.getLeaveType());

        assertEquals(
                start,
                updated.getStartDateTime());

        assertEquals(
                end,
                updated.getEndDateTime());

        assertEquals(
                reason == null ? null : reason.trim(),
                updated.getReason());

        return updated;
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
    // HELPER: GET LEAVE NOTIFICATIONS
    // ==========================================

    private List<NotificationResponse>
            getLeaveNotifications(User recipient) {

        return getNotifications(recipient)
                .stream()
                .filter(notification ->
                        notification.getType()
                                == NotificationType
                                    .EMPLOYEE_LEAVE_CREATED
                        ||
                        notification.getType()
                                == NotificationType
                                    .EMPLOYEE_LEAVE_UPDATED
                        ||
                        notification.getType()
                                == NotificationType
                                    .EMPLOYEE_LEAVE_DELETED)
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
                getNotifications(customer)
                        .isEmpty());

        assertTrue(
                getNotifications(anotherEmployeeAccount)
                        .isEmpty());
    }

    // ==========================================
    // HELPER: ASSERT SINGLE NOTIFICATION
    // ==========================================

    private NotificationResponse assertSingleNotification(
            NotificationType expectedType,
            Long leaveId) {

        List<NotificationResponse> notifications =
                getLeaveNotifications(employeeAccount);

        assertEquals(
                1,
                notifications.size());

        NotificationResponse notification =
                notifications.get(0);

        assertEquals(
                expectedType,
                notification.getType());

        assertEquals(
                NotificationReferenceType.EMPLOYEE_LEAVE,
                notification.getReferenceType());

        assertEquals(
                leaveId,
                notification.getReferenceId());

        assertNotNull(notification.getTitle());

        assertFalse(
                notification.getTitle().isBlank());

        assertNotNull(notification.getMessage());

        assertFalse(
                notification.getMessage().isBlank());

        assertNotNull(notification.getCreatedAt());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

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
                getLeaveNotifications(employeeAccount)
                        .isEmpty());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 1-4
    // CREATE ALL LEAVE TYPES
    // ==========================================

    @ParameterizedTest
    @EnumSource(LeaveType.class)
    void shouldNotifyEmployeeForAllLeaveTypes(
            LeaveType leaveType)
            throws Exception {

        LocalDateTime end = switch (leaveType) {

            case ANNUAL_LEAVE ->
                    futureStart.plusDays(5);

            case SICK_LEAVE ->
                    futureStart.plusDays(2);

            case PERSONAL_LEAVE ->
                    futureStart.plusDays(1);

            case HOURLY_LEAVE ->
                    futureEnd;
        };

        EmployeeLeave leave =
                createLeaveViaApi(
                        leaveType,
                        futureStart,
                        end,
                        ORIGINAL_REASON);

        NotificationResponse notification =
                assertSingleNotification(
                        NotificationType
                                .EMPLOYEE_LEAVE_CREATED,
                        leave.getId());

        assertFalse(
                notification.getMessage()
                        .contains(ORIGINAL_REASON));
    }

    // ==========================================
    // TEST 5
    // UPDATE START DATE
    // ==========================================

    @Test
    void shouldNotifyWhenLeaveStartChanges()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.HOURLY_LEAVE,
                futureStart.plusMinutes(30),
                futureEnd,
                ORIGINAL_REASON);

        assertSingleNotification(
                NotificationType
                        .EMPLOYEE_LEAVE_UPDATED,
                leave.getId());
    }

    // ==========================================
    // TEST 6
    // UPDATE END DATE
    // ==========================================

    @Test
    void shouldNotifyWhenLeaveEndChanges()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd.plusHours(2),
                ORIGINAL_REASON);

        assertSingleNotification(
                NotificationType
                        .EMPLOYEE_LEAVE_UPDATED,
                leave.getId());
    }

    // ==========================================
    // TEST 7
    // UPDATE LEAVE TYPE
    // ==========================================

    @Test
    void shouldNotifyWhenLeaveTypeChanges()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.PERSONAL_LEAVE,
                futureStart,
                futureEnd,
                ORIGINAL_REASON);

        assertSingleNotification(
                NotificationType
                        .EMPLOYEE_LEAVE_UPDATED,
                leave.getId());
    }

    // ==========================================
    // TEST 8
    // UPDATE REASON
    // ==========================================

    @Test
    void shouldNotifyWhenLeaveReasonChanges()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        String newReason =
                "Guncellenmis ozel izin nedeni";

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd,
                newReason);

        NotificationResponse notification =
                assertSingleNotification(
                        NotificationType
                                .EMPLOYEE_LEAVE_UPDATED,
                        leave.getId());

        assertFalse(
                notification.getMessage()
                        .contains(newReason));

        assertFalse(
                notification.getMessage()
                        .contains(ORIGINAL_REASON));
    }

    // ==========================================
    // TEST 9
    // UPDATE MULTIPLE FIELDS
    // ==========================================

    @Test
    void shouldCreateOneNotificationForMultipleChanges()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.ANNUAL_LEAVE,
                futureStart.plusDays(1),
                futureEnd.plusDays(5),
                "Yeni izin nedeni");

        assertSingleNotification(
                NotificationType
                        .EMPLOYEE_LEAVE_UPDATED,
                leave.getId());

        assertEquals(
                1,
                leaveRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // TEST 10
    // IDENTICAL UPDATE
    // ==========================================

    @Test
    void shouldNotNotifyForIdenticalLeaveUpdate()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd,
                ORIGINAL_REASON);

        assertNoNotification();

        // Bosluk farki da gercek degisiklik degildir.

        updateLeaveViaApi(
                leave.getId(),
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd,
                "  " + ORIGINAL_REASON + "  ");

        assertNoNotification();

        assertEquals(
                1,
                leaveRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // TEST 11
    // DELETE LEAVE
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenLeaveDeleted()
            throws Exception {

        EmployeeLeave leave =
                createDefaultLeave();

        Long leaveId = leave.getId();

        mockMvc.perform(delete(
                LEAVE_UPDATE_URL,
                employee.getId(),
                leaveId)
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNoContent());

        assertFalse(
                leaveRepository.existsById(leaveId));

        NotificationResponse notification =
                assertSingleNotification(
                        NotificationType
                                .EMPLOYEE_LEAVE_DELETED,
                        leaveId);

        assertFalse(
                notification.getMessage()
                        .contains(ORIGINAL_REASON));

        assertTrue(
                employeeRepository.existsById(
                        employee.getId()));
    }

    // ==========================================
    // TEST 12
    // EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWithoutAccount()
            throws Exception {

        employee.setUser(null);

        employeeRepository.saveAndFlush(employee);

        EmployeeLeave leave =
                createLeaveViaApi(
                        LeaveType.HOURLY_LEAVE,
                        futureStart,
                        futureEnd,
                        ORIGINAL_REASON);

        assertTrue(
                leaveRepository.existsById(
                        leave.getId()));

        assertNoNotification();
    }

    // ==========================================
    // TEST 13
    // INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyInactiveEmployeeAccount()
            throws Exception {

        employeeAccount.setActive(false);

        userRepository.saveAndFlush(employeeAccount);

        long notificationCountBefore =
                notificationRepository.count();

        EmployeeLeave leave =
                createLeaveViaApi(
                        LeaveType.HOURLY_LEAVE,
                        futureStart,
                        futureEnd,
                        ORIGINAL_REASON);

        assertTrue(
                leaveRepository.existsById(
                        leave.getId()));

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 14
    // UNAUTHORIZED OWNER
    // ==========================================

    @Test
    void shouldNotNotifyWhenAnotherOwnerCreatesLeave()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(anotherOwnerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isNotFound());

        assertTrue(
                leaveRepository
                        .findByEmployeeId(
                                employee.getId())
                        .isEmpty());

        assertNoNotification();
    }

    // ==========================================
    // TEST 15
    // OVERLAPPING LEAVE
    // ==========================================

    @Test
    void shouldNotNotifyWhenLeaveOverlaps()
            throws Exception {

        EmployeeLeave original =
                createDefaultLeave();

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        leaveJson(
                                LeaveType.PERSONAL_LEAVE,
                                futureStart.plusHours(1),
                                futureEnd.plusHours(1),
                                "Cakisan izin")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("OVERLAPPING_LEAVE"));

        assertEquals(
                1,
                leaveRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());

        assertTrue(
                leaveRepository.existsById(
                        original.getId()));

        assertNoNotification();
    }

    // ==========================================
    // TEST 16
    // APPOINTMENT CONFLICT
    // ==========================================

    @Test
    void shouldNotNotifyWhenLeaveConflictsWithAppointment()
            throws Exception {

        Appointment appointment =
                createAppointment(
                        futureStart.plusMinutes(30));

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value(
                            "LEAVE_APPOINTMENT_CONFLICT"));

        assertTrue(
                leaveRepository
                        .findByEmployeeId(
                                employee.getId())
                        .isEmpty());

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
    // TEST 17
    // PAST LEAVE
    // ==========================================

    @Test
    void shouldNotNotifyWhenPastLeaveIsRejected()
            throws Exception {

        LocalDateTime past =
                LocalDateTime.now(ZONE_ID)
                        .minusDays(2);

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        leaveJson(
                                LeaveType.HOURLY_LEAVE,
                                past,
                                past.plusHours(2),
                                "Gecmis izin")))
                .andExpect(status().isBadRequest());

        assertTrue(
                leaveRepository
                        .findByEmployeeId(
                                employee.getId())
                        .isEmpty());

        assertNoNotification();
    }

    // ==========================================
    // TEST 18
    // DELETE STARTED LEAVE
    // ==========================================

    @Test
    void shouldNotNotifyWhenStartedLeaveDeletionRejected()
            throws Exception {

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        EmployeeLeave leave =
                createLeaveFixture(
                        employee,
                        LeaveType.HOURLY_LEAVE,
                        now.minusHours(1),
                        now.plusHours(1));

        mockMvc.perform(delete(
                LEAVE_UPDATE_URL,
                employee.getId(),
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("LEAVE_ALREADY_STARTED"));

        assertTrue(
                leaveRepository.existsById(
                        leave.getId()));

        assertNoNotification();
    }

    // ==========================================
    // TEST 19
    // RECIPIENT AND CONTENT PRIVACY
    // ==========================================

    @Test
    void shouldProtectPrivateLeaveReasonAndRecipient()
            throws Exception {

        String privateReason =
                "PRIVATE_MEDICAL_INFORMATION_123";

        EmployeeLeave leave =
                createLeaveViaApi(
                        LeaveType.SICK_LEAVE,
                        futureStart,
                        futureStart.plusDays(2),
                        privateReason);

        NotificationResponse notification =
                assertSingleNotification(
                        NotificationType
                                .EMPLOYEE_LEAVE_CREATED,
                        leave.getId());

        assertEquals(
                privateReason,
                getLeave(leave.getId()).getReason());

        assertFalse(
                notification.getTitle()
                        .contains(privateReason));

        assertFalse(
                notification.getMessage()
                        .contains(privateReason));

        assertFalse(
                notification.getMessage()
                        .contains(employeeAccount.getEmail()));

        assertFalse(
                notification.getMessage()
                        .contains(employeeAccount.getPhone()));

        assertTrue(
                getNotifications(anotherEmployeeAccount)
                        .isEmpty());

        assertTrue(
                getNotifications(customer)
                        .isEmpty());
    }

    // ==========================================
    // TEST 20
    // TRANSACTION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackLeaveAndNotificationTogether()
            throws Exception {

        EmployeeLeave leave =
                createLeaveViaApi(
                        LeaveType.HOURLY_LEAVE,
                        futureStart,
                        futureEnd,
                        ORIGINAL_REASON);

        NotificationResponse notification =
                assertSingleNotification(
                        NotificationType
                                .EMPLOYEE_LEAVE_CREATED,
                        leave.getId());

        Long leaveId = leave.getId();

        Long notificationId =
                notification.getId();

        assertTrue(
                leaveRepository.existsById(leaveId));

        assertTrue(
                notificationRepository
                        .existsById(notificationId));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        assertFalse(
                leaveRepository.existsById(leaveId));

        assertFalse(
                notificationRepository
                        .existsById(notificationId));
    }
}