package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Notification;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.NotificationRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeNotificationDeduplicationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private EmployeeLeaveRepository employeeLeaveRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String TITLE =
            "Test bildirimi";

    private static final String MESSAGE =
            "Test bildirim mesaji";

    private static final NotificationType CONFIRMED =
            NotificationType.APPOINTMENT_CONFIRMED;

    private static final NotificationType HOURS_UPDATED =
            NotificationType.EMPLOYEE_WORKING_HOURS_UPDATED;

    private static final NotificationType LEAVE_UPDATED =
            NotificationType.EMPLOYEE_LEAVE_UPDATED;

    private static final NotificationType SERVICE_ASSIGNED =
            NotificationType.EMPLOYEE_SERVICE_ASSIGNED;

    private static final NotificationType SERVICE_REMOVED =
            NotificationType.EMPLOYEE_SERVICE_REMOVED;

    private static final NotificationType PROFILE_UPDATED =
            NotificationType.EMPLOYEE_PROFILE_UPDATED;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User account;

    private User customer;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private String ownerToken;

    private LocalDateTime leaveStart;

    private LocalDateTime leaveEnd;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Test Owner",
                "BARBER_OWNER");

        account = createUser(
                "Mehmet Yilmaz",
                "EMPLOYEE");

        customer = createUser(
                "Test Customer",
                "CUSTOMER");

        shop = createShop();

        employee = createEmployee();

        service = createService();

        ownerToken = "Bearer "
                + jwtService.generateToken(owner);

        leaveStart = LocalDateTime.now(ZONE_ID)
                .toLocalDate()
                .plusDays(7)
                .atTime(10, 0);

        leaveEnd = leaveStart.plusHours(2);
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

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Test Barber Shop");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress("Test Mahallesi No 10");

        barberShop.setPhone("05550001122");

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

        newEmployee.setName(account.getName());

        newEmployee.setPhone(account.getPhone());

        newEmployee.setSpecialization("Sac Kesimi");

        newEmployee.setDescription("Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(shop);

        newEmployee.setUser(account);

        return employeeRepository
                .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================

    private BarberService createService() {

        BarberService barberService =
                new BarberService();

        barberService.setName("Sac Kesimi");

        barberService.setDescription("Test hizmeti");

        barberService.setPrice(
                new BigDecimal("300.00"));

        barberService.setDurationMinutes(30);

        barberService.setActive(true);

        barberService.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(barberService);
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT NOTIFICATION
    // ==========================================

    private boolean createAppointmentNotification(
            User recipient,
            NotificationType type,
            Long appointmentId) {

        return notificationService.createNotification(

                recipient.getId(),

                type,

                TITLE,

                MESSAGE,

                NotificationReferenceType.APPOINTMENT,

                appointmentId);
    }

    // ==========================================
    // HELPER: DEDUPLICATION KEY
    // ==========================================

    private String appointmentKey(
            User recipient,
            NotificationType type,
            Long appointmentId) {

        return "APPOINTMENT:"
                + appointmentId
                + ":"
                + type.name()
                + ":USER:"
                + recipient.getId();
    }

    // ==========================================
    // HELPER: FIND STORED NOTIFICATION
    // ==========================================

    private Notification findStoredNotification(
            User recipient,
            NotificationType type,
            Long appointmentId) {

        entityManager.flush();

        entityManager.clear();

        return notificationRepository
                .findByDeduplicationKey(
                        appointmentKey(
                                recipient,
                                type,
                                appointmentId))
                .orElseThrow();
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

    private List<NotificationResponse>
            getNotificationsByType(
                    User recipient,
                    NotificationType type) {

        return getNotifications(recipient)
                .stream()
                .filter(notification ->
                        notification.getType() == type)
                .toList();
    }

    // ==========================================
    // HELPER: ASSERT NOTIFICATION COUNT
    // ==========================================

    private void assertNotificationCount(
            NotificationType type,
            int expectedCount) {

        assertEquals(
                expectedCount,
                getNotificationsByType(
                        account,
                        type).size());
    }

    // ==========================================
    // HELPER: ASSERT UNIQUE NOTIFICATION IDS
    // ==========================================

    private void assertUniqueNotificationIds(
            NotificationType type,
            int expectedCount) {

        List<NotificationResponse> notifications =
                getNotificationsByType(
                        account,
                        type);

        assertEquals(
                expectedCount,
                notifications.size());

        long distinctIds = notifications
                .stream()
                .map(NotificationResponse::getId)
                .distinct()
                .count();

        assertEquals(
                expectedCount,
                distinctIds);

        // Her olay ayri deduplication
        // anahtarina sahip olmalidir.

        long distinctKeys = notifications
                .stream()
                .map(notification ->
                        notificationRepository
                                .findById(
                                        notification.getId())
                                .orElseThrow()
                                .getDeduplicationKey())
                .distinct()
                .count();

        assertEquals(
                expectedCount,
                distinctKeys);
    }

    // ==========================================
    // HELPER: EMPLOYEE BASE PATH
    // ==========================================

    private String employeePath() {

        return "/api/owner/employees/"
                + employee.getId();
    }

    // ==========================================
    // HELPER: WORKING HOURS JSON
    // ==========================================

    private String workingHoursJson(
            DayOfWeek day,
            String startTime,
            String endTime) {

        return """
                {
                    "dayOfWeek": "%s",
                    "startTime": "%s",
                    "endTime": "%s",
                    "workingDay": true
                }
                """.formatted(
                        day.name(),
                        startTime,
                        endTime);
    }

    // ==========================================
    // HELPER: SAVE WORKING HOURS
    // ==========================================

    private void saveWorkingHours(
            String startTime,
            String endTime)
            throws Exception {

        mockMvc.perform(

                put(employeePath()
                        + "/working-hours")

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(
                            workingHoursJson(
                                    DayOfWeek.MONDAY,
                                    startTime,
                                    endTime)))

                .andExpect(status().isOk());
    }

    // ==========================================
    // HELPER: SAVE WEEKLY SCHEDULE
    // ==========================================

    private void saveWeeklySchedule(
            String startTime,
            String endTime)
            throws Exception {

        String json = Arrays.stream(
                        DayOfWeek.values())

                .map(day -> workingHoursJson(
                        day,
                        startTime,
                        endTime))

                .collect(
                        Collectors.joining(
                                ",",
                                "[",
                                "]"));

        mockMvc.perform(

                put(employeePath()
                        + "/working-hours/weekly")

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isOk());
    }

    // ==========================================
    // HELPER: LEAVE JSON
    // ==========================================

    private String leaveJson(
            LocalDateTime start,
            LocalDateTime end,
            String reason) {

        return """
                {
                    "leaveType": "PERSONAL_LEAVE",
                    "startDateTime": "%s",
                    "endDateTime": "%s",
                    "reason": "%s"
                }
                """.formatted(
                        start,
                        end,
                        reason);
    }

    // ==========================================
    // HELPER: CREATE LEAVE
    // ==========================================

    private Long createLeave()
            throws Exception {

        mockMvc.perform(

                post(employeePath()
                        + "/leaves")

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(
                            leaveJson(
                                    leaveStart,
                                    leaveEnd,
                                    "Test izin")))

                .andExpect(status().isCreated());

        return employeeLeaveRepository
                .findByEmployeeId(
                        employee.getId())
                .get(0)
                .getId();
    }

    // ==========================================
    // HELPER: UPDATE LEAVE
    // ==========================================

    private void updateLeave(
            Long leaveId,
            LocalDateTime start,
            LocalDateTime end,
            String reason)
            throws Exception {

        mockMvc.perform(

                put(employeePath()
                        + "/leaves/"
                        + leaveId)

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(
                            leaveJson(
                                    start,
                                    end,
                                    reason)))

                .andExpect(status().isOk());
    }

    // ==========================================
    // HELPER: SERVICE ASSIGNMENT JSON
    // ==========================================

    private String assignmentJson() {

        return """
                {
                    "serviceId": %d
                }
                """.formatted(service.getId());
    }

    // ==========================================
    // HELPER: ASSIGN SERVICE
    // ==========================================

    private void assignService()
            throws Exception {

        mockMvc.perform(

                post(employeePath()
                        + "/services")

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(assignmentJson()))

                .andExpect(status().isCreated());
    }

    // ==========================================
    // HELPER: REMOVE SERVICE
    // ==========================================

    private void removeService()
            throws Exception {

        mockMvc.perform(

                delete(employeePath()
                        + "/services/"
                        + service.getId())

                    .header(
                            "Authorization",
                            ownerToken))

                .andExpect(status().isNoContent());
    }

    // ==========================================
    // HELPER: UPDATE PROFILE
    // ==========================================

    private void updateProfile(
            String name,
            String phone)
            throws Exception {

        String json = """
                {
                    "name": "%s",
                    "phone": "%s",
                    "specialization": "Sac Kesimi",
                    "description": "Test calisani"
                }
                """.formatted(
                        name,
                        phone);

        mockMvc.perform(

                put(employeePath())

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isOk());
    }

    // ==========================================
    // TEST 01
    // SAME APPOINTMENT NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateAppointmentNotification() {

        Long appointmentId = 101L;

        long before = notificationRepository.count();

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification first =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification remaining =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertEquals(
                first.getId(),
                remaining.getId());

        assertEquals(
                before + 1,
                notificationRepository.count());

        assertNotificationCount(CONFIRMED, 1);
    }

    // ==========================================
    // TEST 02
    // DIFFERENT RECIPIENTS
    // ==========================================

    @Test
    void shouldAllowSameNotificationForDifferentRecipients() {

        Long appointmentId = 101L;

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        assertTrue(
                createAppointmentNotification(
                        customer,
                        CONFIRMED,
                        appointmentId));

        Notification employeeNotification =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        Notification customerNotification =
                findStoredNotification(
                        customer,
                        CONFIRMED,
                        appointmentId);

        assertNotEquals(
                employeeNotification.getId(),
                customerNotification.getId());

        assertNotEquals(
                employeeNotification.getDeduplicationKey(),
                customerNotification.getDeduplicationKey());

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        assertFalse(
                createAppointmentNotification(
                        customer,
                        CONFIRMED,
                        appointmentId));

        assertEquals(
                1,
                getNotifications(account).size());

        assertEquals(
                1,
                getNotifications(customer).size());
    }

    // ==========================================
    // TEST 03
    // DIFFERENT APPOINTMENTS
    // ==========================================

    @Test
    void shouldAllowNotificationsForDifferentAppointments() {

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        101L));

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        102L));

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        101L));

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        102L));

        assertUniqueNotificationIds(
                CONFIRMED,
                2);

        assertTrue(
                notificationRepository
                        .existsByDeduplicationKey(
                                appointmentKey(
                                        account,
                                        CONFIRMED,
                                        101L)));

        assertTrue(
                notificationRepository
                        .existsByDeduplicationKey(
                                appointmentKey(
                                        account,
                                        CONFIRMED,
                                        102L)));
    }

    // ==========================================
    // TEST 04
    // DIFFERENT NOTIFICATION TYPES
    // ==========================================

    @Test
    void shouldAllowDifferentTypesForSameAppointment() {

        Long appointmentId = 101L;

        NotificationType created =
                NotificationType.APPOINTMENT_CREATED;

        assertTrue(
                createAppointmentNotification(
                        account,
                        created,
                        appointmentId));

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        assertFalse(
                createAppointmentNotification(
                        account,
                        created,
                        appointmentId));

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification first =
                findStoredNotification(
                        account,
                        created,
                        appointmentId);

        Notification second =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertNotEquals(
                first.getId(),
                second.getId());

        assertNotEquals(
                first.getDeduplicationKey(),
                second.getDeduplicationKey());

        assertNotificationCount(created, 1);

        assertNotificationCount(CONFIRMED, 1);
    }

    // ==========================================
    // TEST 05
    // READ NOTIFICATION
    // ==========================================

    @Test
    void shouldNotRecreateReadNotification() {

        Long appointmentId = 101L;

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification original =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        notificationService.markAsRead(
                original.getId(),
                account.getEmail());

        Notification readNotification =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertTrue(readNotification.isRead());

        assertNotNull(
                readNotification.getReadAt());

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification remaining =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertEquals(
                original.getId(),
                remaining.getId());

        assertTrue(remaining.isRead());

        assertEquals(
                readNotification.getReadAt(),
                remaining.getReadAt());

        assertEquals(
                0L,
                notificationService
                        .getUnreadCount(
                                account.getEmail())
                        .getUnreadCount());

        assertNotificationCount(CONFIRMED, 1);
    }

    // ==========================================
    // TEST 06
    // DELETED NOTIFICATION
    // ==========================================

    @Test
    void shouldNotRecreateDeletedNotification() {

        Long appointmentId = 101L;

        assertTrue(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification original =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        notificationService.deleteNotification(
                original.getId(),
                account.getEmail());

        Notification deletedNotification =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertTrue(
                deletedNotification.isDeleted());

        assertNotNull(
                deletedNotification.getDeletedAt());

        long countBefore =
                notificationRepository.count();

        assertFalse(
                createAppointmentNotification(
                        account,
                        CONFIRMED,
                        appointmentId));

        Notification remaining =
                findStoredNotification(
                        account,
                        CONFIRMED,
                        appointmentId);

        assertEquals(
                original.getId(),
                remaining.getId());

        assertTrue(remaining.isDeleted());

        assertEquals(
                deletedNotification.getDeletedAt(),
                remaining.getDeletedAt());

        assertEquals(
                countBefore,
                notificationRepository.count());

        assertNotificationCount(CONFIRMED, 0);

        assertTrue(
                notificationRepository
                        .existsByDeduplicationKey(
                                appointmentKey(
                                        account,
                                        CONFIRMED,
                                        appointmentId)));
    }

    // ==========================================
    // TEST 07
    // IDENTICAL WORKING HOURS
    // ==========================================

    @Test
    void shouldNotNotifyForIdenticalWorkingHours()
            throws Exception {

        saveWorkingHours(
                "09:00",
                "18:00");

        assertNotificationCount(
                HOURS_UPDATED,
                1);

        Long originalId =
                getNotificationsByType(
                        account,
                        HOURS_UPDATED)
                        .get(0)
                        .getId();

        saveWorkingHours(
                "09:00",
                "18:00");

        saveWorkingHours(
                "09:00",
                "18:00");

        assertNotificationCount(
                HOURS_UPDATED,
                1);

        assertEquals(
                originalId,
                getNotificationsByType(
                        account,
                        HOURS_UPDATED)
                        .get(0)
                        .getId());
    }

    // ==========================================
    // TEST 08
    // DIFFERENT WORKING HOURS
    // ==========================================

    @Test
    void shouldNotifyForEveryActualWorkingHoursChange()
            throws Exception {

        saveWorkingHours(
                "09:00",
                "18:00");

        saveWorkingHours(
                "10:00",
                "18:00");

        saveWorkingHours(
                "10:00",
                "19:00");

        // Ilk programa donmek de yeni
        // bir degisikliktir.

        saveWorkingHours(
                "09:00",
                "18:00");

        assertUniqueNotificationIds(
                HOURS_UPDATED,
                4);

        saveWorkingHours(
                "09:00",
                "18:00");

        assertNotificationCount(
                HOURS_UPDATED,
                4);
    }

    // ==========================================
    // TEST 09
    // IDENTICAL WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldNotNotifyForIdenticalWeeklySchedule()
            throws Exception {

        saveWeeklySchedule(
                "09:00",
                "18:00");

        assertNotificationCount(
                HOURS_UPDATED,
                1);

        saveWeeklySchedule(
                "09:00",
                "18:00");

        assertNotificationCount(
                HOURS_UPDATED,
                1);

        saveWeeklySchedule(
                "10:00",
                "19:00");

        assertUniqueNotificationIds(
                HOURS_UPDATED,
                2);

        saveWeeklySchedule(
                "10:00",
                "19:00");

        assertNotificationCount(
                HOURS_UPDATED,
                2);
    }

    // ==========================================
    // TEST 10
    // IDENTICAL LEAVE UPDATE
    // ==========================================

    @Test
    void shouldNotNotifyForIdenticalLeaveUpdate()
            throws Exception {

        Long leaveId = createLeave();

        assertNotificationCount(
                NotificationType.EMPLOYEE_LEAVE_CREATED,
                1);

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd,
                "Test izin");

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd,
                "   Test izin   ");

        assertNotificationCount(
                LEAVE_UPDATED,
                0);

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd.plusHours(1),
                "Test izin");

        assertNotificationCount(
                LEAVE_UPDATED,
                1);

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd.plusHours(1),
                "Test izin");

        assertNotificationCount(
                LEAVE_UPDATED,
                1);
    }

    // ==========================================
    // TEST 11
    // MULTIPLE LEAVE UPDATES
    // ==========================================

    @Test
    void shouldNotifyForEveryActualLeaveChange()
            throws Exception {

        Long leaveId = createLeave();

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd.plusHours(1),
                "Test izin");

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd.plusHours(2),
                "Test izin");

        updateLeave(
                leaveId,
                leaveStart,
                leaveEnd,
                "Test izin");

        assertUniqueNotificationIds(
                LEAVE_UPDATED,
                3);

        List<NotificationResponse> notifications =
                getNotificationsByType(
                        account,
                        LEAVE_UPDATED);

        for (NotificationResponse notification
                : notifications) {

            assertEquals(
                    leaveId,
                    notification.getReferenceId());

            assertEquals(
                    NotificationReferenceType.EMPLOYEE_LEAVE,
                    notification.getReferenceType());
        }

        assertNotificationCount(
                NotificationType.EMPLOYEE_LEAVE_CREATED,
                1);
    }

    // ==========================================
    // TEST 12
    // DUPLICATE SERVICE ASSIGNMENT
    // ==========================================

    @Test
    void shouldNotNotifyForDuplicateServiceAssignment()
            throws Exception {

        assignService();

        assertNotificationCount(
                SERVICE_ASSIGNED,
                1);

        Long originalId =
                getNotificationsByType(
                        account,
                        SERVICE_ASSIGNED)
                        .get(0)
                        .getId();

        mockMvc.perform(

                post(employeePath()
                        + "/services")

                    .header(
                            "Authorization",
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(assignmentJson()))

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                                .value(
                                    "ASSIGNMENT_ALREADY_EXISTS"));

        assertNotificationCount(
                SERVICE_ASSIGNED,
                1);

        assertEquals(
                originalId,
                getNotificationsByType(
                        account,
                        SERVICE_ASSIGNED)
                        .get(0)
                        .getId());
    }

    // ==========================================
    // TEST 13
    // REMOVE AND REASSIGN SERVICE
    // ==========================================

    @Test
    void shouldNotifyWhenRemovedServiceAssignedAgain()
            throws Exception {

        assignService();

        removeService();

        assignService();

        removeService();

        assignService();

        assertUniqueNotificationIds(
                SERVICE_ASSIGNED,
                3);

        assertUniqueNotificationIds(
                SERVICE_REMOVED,
                2);

        assertEquals(
                5,
                getNotifications(account).size());

        for (NotificationResponse notification
                : getNotifications(account)) {

            assertEquals(
                    service.getId(),
                    notification.getReferenceId());

            assertEquals(
                    NotificationReferenceType.BARBER_SERVICE,
                    notification.getReferenceType());
        }
    }

    // ==========================================
    // TEST 14
    // IDENTICAL PROFILE UPDATE
    // ==========================================

    @Test
    void shouldNotNotifyForIdenticalProfileUpdate()
            throws Exception {

        updateProfile(
                "Mehmet Yilmaz",
                "05551234567");

        assertNotificationCount(
                PROFILE_UPDATED,
                0);

        updateProfile(
                "Mehmet Kaya",
                "05551234567");

        assertNotificationCount(
                PROFILE_UPDATED,
                1);

        updateProfile(
                "Mehmet Kaya",
                "05551234567");

        updateProfile(
                "   Mehmet Kaya   ",
                "   05551234567   ");

        assertNotificationCount(
                PROFILE_UPDATED,
                1);
    }

    // ==========================================
    // TEST 15
    // MULTIPLE PROFILE UPDATES
    // ==========================================

    @Test
    void shouldNotifyForEveryActualProfileChange()
            throws Exception {

        updateProfile(
                "Mehmet Kaya",
                "05551234567");

        updateProfile(
                "Mehmet Demir",
                "05559998877");

        // Orijinal profile donmek de
        // gercek bir degisikliktir.

        updateProfile(
                "Mehmet Yilmaz",
                "05551234567");

        assertUniqueNotificationIds(
                PROFILE_UPDATED,
                3);

        updateProfile(
                "Mehmet Yilmaz",
                "05551234567");

        assertNotificationCount(
                PROFILE_UPDATED,
                3);

        for (NotificationResponse notification
                : getNotificationsByType(
                        account,
                        PROFILE_UPDATED)) {

            assertEquals(
                    employee.getId(),
                    notification.getReferenceId());

            assertEquals(
                    NotificationReferenceType.EMPLOYEE,
                    notification.getReferenceType());
        }

        assertTrue(
                getNotifications(owner).isEmpty());

        assertTrue(
                getNotifications(customer).isEmpty());
    }
}