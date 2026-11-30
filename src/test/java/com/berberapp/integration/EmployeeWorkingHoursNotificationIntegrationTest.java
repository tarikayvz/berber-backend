package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.NotificationRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeWorkingHoursNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String WORKING_HOURS_URL =
            "/api/owner/employees/{employeeId}/working-hours";

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final NotificationType NOTIFICATION_TYPE =
            NotificationType.EMPLOYEE_WORKING_HOURS_UPDATED;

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
    private EmployeeWorkingHoursRepository workingHoursRepository;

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
    // HELPER: CREATE WORKING HOURS FIXTURE
    // ==========================================

    private EmployeeWorkingHours createWorkingHours(
            Employee assignedEmployee,
            DayOfWeek day,
            LocalTime startTime,
            LocalTime endTime,
            boolean workingDay) {

        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

        hours.setEmployee(assignedEmployee);

        hours.setDayOfWeek(day);

        hours.setStartTime(startTime);

        hours.setEndTime(endTime);

        hours.setWorkingDay(workingDay);

        return workingHoursRepository
                .saveAndFlush(hours);
    }

    // ==========================================
    // HELPER: CREATE MONDAY FIXTURE
    // ==========================================

    private EmployeeWorkingHours createMonday() {

        return createWorkingHours(
                employee,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);
    }

    // ==========================================
    // HELPER: CREATE WEEKLY FIXTURE
    // ==========================================

    private void createWeeklyFixture() {

        for (DayOfWeek day : DayOfWeek.values()) {

            boolean workingDay =
                    day != DayOfWeek.SUNDAY;

            createWorkingHours(
                    employee,
                    day,
                    workingDay
                        ? LocalTime.of(9, 0)
                        : null,
                    workingDay
                        ? LocalTime.of(18, 0)
                        : null,
                    workingDay);
        }
    }

    // ==========================================
    // HELPER: CREATE FUTURE APPOINTMENT
    // ==========================================

    private Appointment createFutureAppointment() {

        LocalDate date =
                LocalDate.now(ZONE_ID).plusDays(7);

        LocalDateTime startDateTime =
                date.atTime(10, 0);

        createWorkingHours(
                employee,
                date.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);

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

    private String jsonString(String value) {

        return value == null
                ? "null"
                : "\"" + value + "\"";
    }

    private String workingHoursJson(
            String day,
            String startTime,
            String endTime,
            Boolean workingDay) {

        return """
                {
                    "dayOfWeek": %s,
                    "startTime": %s,
                    "endTime": %s,
                    "workingDay": %s
                }
                """.formatted(
                        jsonString(day),
                        jsonString(startTime),
                        jsonString(endTime),
                        workingDay);
    }

    private String weeklyScheduleJson(
            String startTime,
            String endTime) {

        StringBuilder json =
                new StringBuilder("[");

        for (DayOfWeek day : DayOfWeek.values()) {

            if (json.length() > 1) {

                json.append(",");
            }

            boolean workingDay =
                    day != DayOfWeek.SUNDAY;

            json.append(
                    workingHoursJson(
                            day.name(),
                            workingDay
                                ? startTime
                                : null,
                            workingDay
                                ? endTime
                                : null,
                            workingDay));
        }

        json.append("]");

        return json.toString();
    }

    // ==========================================
    // HELPER: UPDATE DAILY WORKING HOURS
    // ==========================================

    private void updateDaily(
            DayOfWeek day,
            String startTime,
            String endTime,
            boolean workingDay)
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        "Bearer " + ownerToken)
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        workingHoursJson(
                                day.name(),
                                startTime,
                                endTime,
                                workingDay)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .isNumber())
                .andExpect(jsonPath("$.employeeId")
                        .value(
                            employee.getId().intValue()))
                .andExpect(jsonPath("$.dayOfWeek")
                        .value(day.name()))
                .andExpect(jsonPath("$.workingDay")
                        .value(workingDay));
    }

    // ==========================================
    // HELPER: UPDATE WEEKLY SCHEDULE
    // ==========================================

    private void updateWeekly(
            String startTime,
            String endTime)
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL + "/weekly",
                employee.getId())
                .header(
                        "Authorization",
                        "Bearer " + ownerToken)
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        weeklyScheduleJson(
                                startTime,
                                endTime)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(7));
    }

    // ==========================================
    // HELPER: GET WORKING HOURS
    // ==========================================

    private EmployeeWorkingHours getWorkingHours(
            DayOfWeek day) {

        return workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        employee.getId(),
                        day)
                .orElseThrow();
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
    // HELPER: GET WORKING HOURS NOTIFICATIONS
    // ==========================================

    private List<NotificationResponse>
            getWorkingHoursNotifications(
                    User recipient) {

        return getNotifications(recipient)
                .stream()
                .filter(notification ->
                        notification.getType()
                            == NOTIFICATION_TYPE)
                .toList();
    }

    // ==========================================
    // HELPER: ASSERT RECIPIENT ISOLATION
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
                getNotifications(anotherEmployeeAccount)
                        .isEmpty());
    }

    // ==========================================
    // HELPER: ASSERT SINGLE NOTIFICATION
    // ==========================================

    private NotificationResponse assertSingleNotification(
            NotificationReferenceType referenceType,
            Long referenceId) {

        List<NotificationResponse> notifications =
                getWorkingHoursNotifications(
                        employeeAccount);

        assertEquals(
                1,
                notifications.size());

        NotificationResponse notification =
                notifications.get(0);

        assertEquals(
                NOTIFICATION_TYPE,
                notification.getType());

        assertEquals(
                referenceType,
                notification.getReferenceType());

        assertEquals(
                referenceId,
                notification.getReferenceId());

        assertNotNull(notification.getTitle());

        assertFalse(
                notification.getTitle().isBlank());

        assertNotNull(notification.getMessage());

        assertFalse(
                notification.getMessage().isBlank());

        assertFalse(notification.isRead());

        assertNull(notification.getReadAt());

        assertNotNull(notification.getCreatedAt());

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
    // HELPER: ASSERT DAILY NOTIFICATION
    // ==========================================

    private NotificationResponse assertDailyNotification(
            DayOfWeek day) {

        EmployeeWorkingHours hours =
                getWorkingHours(day);

        return assertSingleNotification(
                NotificationReferenceType
                        .EMPLOYEE_WORKING_HOURS,
                hours.getId());
    }

    // ==========================================
    // HELPER: ASSERT WEEKLY NOTIFICATION
    // ==========================================

    private NotificationResponse assertWeeklyNotification() {

        return assertSingleNotification(
                NotificationReferenceType.EMPLOYEE,
                employee.getId());
    }

    // ==========================================
    // HELPER: ASSERT NO NOTIFICATION
    // ==========================================

    private void assertNoNotification() {

        assertTrue(
                getWorkingHoursNotifications(
                        employeeAccount)
                        .isEmpty());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 1
    // CREATE DAILY WORKING HOURS
    // ==========================================

    @Test
    void shouldNotifyWhenWorkingHoursCreated()
            throws Exception {

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        EmployeeWorkingHours saved =
                getWorkingHours(DayOfWeek.MONDAY);

        assertTrue(saved.isWorkingDay());

        assertEquals(
                LocalTime.of(9, 0),
                saved.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                saved.getEndTime());

        assertDailyNotification(
                DayOfWeek.MONDAY);
    }

    // ==========================================
    // TEST 2
    // START TIME CHANGED
    // ==========================================

    @Test
    void shouldNotifyWhenStartTimeChanges()
            throws Exception {

        EmployeeWorkingHours original =
                createMonday();

        Long originalId = original.getId();

        updateDaily(
                DayOfWeek.MONDAY,
                "10:00",
                "18:00",
                true);

        EmployeeWorkingHours updated =
                getWorkingHours(DayOfWeek.MONDAY);

        assertEquals(
                originalId,
                updated.getId());

        assertEquals(
                LocalTime.of(10, 0),
                updated.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                updated.getEndTime());

        assertDailyNotification(
                DayOfWeek.MONDAY);
    }

    // ==========================================
    // TEST 3
    // END TIME CHANGED
    // ==========================================

    @Test
    void shouldNotifyWhenEndTimeChanges()
            throws Exception {

        createMonday();

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "20:00",
                true);

        EmployeeWorkingHours updated =
                getWorkingHours(DayOfWeek.MONDAY);

        assertEquals(
                LocalTime.of(9, 0),
                updated.getStartTime());

        assertEquals(
                LocalTime.of(20, 0),
                updated.getEndTime());

        assertDailyNotification(
                DayOfWeek.MONDAY);
    }

    // ==========================================
    // TEST 4
    // WORKING DAY TO DAY OFF
    // ==========================================

    @Test
    void shouldNotifyWhenWorkingDayBecomesDayOff()
            throws Exception {

        createMonday();

        updateDaily(
                DayOfWeek.MONDAY,
                null,
                null,
                false);

        EmployeeWorkingHours updated =
                getWorkingHours(DayOfWeek.MONDAY);

        assertFalse(updated.isWorkingDay());

        assertNull(updated.getStartTime());

        assertNull(updated.getEndTime());

        assertDailyNotification(
                DayOfWeek.MONDAY);
    }

    // ==========================================
    // TEST 5
    // DAY OFF TO WORKING DAY
    // ==========================================

    @Test
    void shouldNotifyWhenDayOffBecomesWorkingDay()
            throws Exception {

        createWorkingHours(
                employee,
                DayOfWeek.MONDAY,
                null,
                null,
                false);

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        EmployeeWorkingHours updated =
                getWorkingHours(DayOfWeek.MONDAY);

        assertTrue(updated.isWorkingDay());

        assertEquals(
                LocalTime.of(9, 0),
                updated.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                updated.getEndTime());

        assertDailyNotification(
                DayOfWeek.MONDAY);
    }

    // ==========================================
    // TEST 6
    // REPEATED IDENTICAL DAILY UPDATE
    // ==========================================

    @Test
    void shouldNotCreateDuplicateForIdenticalDailyUpdate()
            throws Exception {

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        NotificationResponse first =
                assertDailyNotification(
                        DayOfWeek.MONDAY);

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        NotificationResponse second =
                assertDailyNotification(
                        DayOfWeek.MONDAY);

        assertEquals(
                first.getId(),
                second.getId());

        assertEquals(
                1,
                workingHoursRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // TEST 7
    // CREATE WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldCreateOneNotificationForWeeklySchedule()
            throws Exception {

        updateWeekly(
                "09:00",
                "18:00");

        List<EmployeeWorkingHours> schedule =
                workingHoursRepository
                        .findByEmployeeId(
                                employee.getId());

        assertEquals(7, schedule.size());

        assertEquals(
                6L,
                schedule.stream()
                        .filter(
                            EmployeeWorkingHours::isWorkingDay)
                        .count());

        assertFalse(
                getWorkingHours(DayOfWeek.SUNDAY)
                        .isWorkingDay());

        assertWeeklyNotification();
    }

    // ==========================================
    // TEST 8
    // UPDATE WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldCreateOneNotificationWhenWeeklyScheduleChanges()
            throws Exception {

        createWeeklyFixture();

        updateWeekly(
                "10:00",
                "20:00");

        assertEquals(
                7,
                workingHoursRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());

        for (DayOfWeek day : DayOfWeek.values()) {

            EmployeeWorkingHours hours =
                    getWorkingHours(day);

            if (day == DayOfWeek.SUNDAY) {

                assertFalse(hours.isWorkingDay());

                assertNull(hours.getStartTime());

                assertNull(hours.getEndTime());

            } else {

                assertTrue(hours.isWorkingDay());

                assertEquals(
                        LocalTime.of(10, 0),
                        hours.getStartTime());

                assertEquals(
                        LocalTime.of(20, 0),
                        hours.getEndTime());
            }
        }

        assertWeeklyNotification();
    }

    // ==========================================
    // TEST 9
    // UNCHANGED WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldNotNotifyWhenWeeklyScheduleIsUnchanged()
            throws Exception {

        createWeeklyFixture();

        updateWeekly(
                "09:00",
                "18:00");

        assertEquals(
                7,
                workingHoursRepository
                        .findByEmployeeId(
                                employee.getId())
                        .size());

        assertNoNotification();
    }

    // ==========================================
    // TEST 10
    // EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyEmployeeWithoutLinkedAccount()
            throws Exception {

        employee.setUser(null);

        employeeRepository.saveAndFlush(employee);

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        assertTrue(
                getWorkingHours(DayOfWeek.MONDAY)
                        .isWorkingDay());

        assertNoNotification();
    }

    // ==========================================
    // TEST 11
    // INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldNotNotifyInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        long notificationCountBefore =
                notificationRepository.count();

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        assertTrue(
                getWorkingHours(DayOfWeek.MONDAY)
                        .isWorkingDay());

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 12
    // INACTIVE USER ACCOUNT
    // ==========================================

    @Test
    void shouldNotNotifyInactiveEmployeeAccount()
            throws Exception {

        employeeAccount.setActive(false);

        userRepository.saveAndFlush(employeeAccount);

        long notificationCountBefore =
                notificationRepository.count();

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        assertTrue(
                getWorkingHours(DayOfWeek.MONDAY)
                        .isWorkingDay());

        assertEquals(
                notificationCountBefore,
                notificationRepository.count());

        assertOtherRecipientsHaveNoNotifications();
    }

    // ==========================================
    // TEST 13
    // UNAUTHORIZED OWNER
    // ==========================================

    @Test
    void shouldNotNotifyWhenAnotherOwnerUpdatesSchedule()
            throws Exception {

        createMonday();

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        "Bearer " + anotherOwnerToken)
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        workingHoursJson(
                                "MONDAY",
                                "12:00",
                                "20:00",
                                true)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("EMPLOYEE_NOT_FOUND"));

        EmployeeWorkingHours unchanged =
                getWorkingHours(DayOfWeek.MONDAY);

        assertEquals(
                LocalTime.of(9, 0),
                unchanged.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                unchanged.getEndTime());

        assertNoNotification();
    }

    // ==========================================
    // TEST 14
    // ACTIVE APPOINTMENT CONFLICT
    // ==========================================

    @Test
    void shouldNotNotifyWhenScheduleConflictsWithAppointment()
            throws Exception {

        Appointment appointment =
                createFutureAppointment();

        DayOfWeek day =
                appointment.getStartDateTime()
                        .getDayOfWeek();

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        "Bearer " + ownerToken)
                .contentType(
                        MediaType.APPLICATION_JSON)
                .content(
                        workingHoursJson(
                                day.name(),
                                "12:00",
                                "18:00",
                                true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value(
                            "APPOINTMENT_SCHEDULE_CONFLICT"));

        EmployeeWorkingHours unchanged =
                getWorkingHours(day);

        assertEquals(
                LocalTime.of(9, 0),
                unchanged.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                unchanged.getEndTime());

        Appointment unchangedAppointment =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                unchangedAppointment.getStatus());

        assertNoNotification();
    }

    // ==========================================
    // TEST 15
    // TRANSACTION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackWorkingHoursAndNotificationTogether()
            throws Exception {

        updateDaily(
                DayOfWeek.MONDAY,
                "09:00",
                "18:00",
                true);

        EmployeeWorkingHours hours =
                getWorkingHours(DayOfWeek.MONDAY);

        NotificationResponse notification =
                assertDailyNotification(
                        DayOfWeek.MONDAY);

        Long workingHoursId =
                hours.getId();

        Long notificationId =
                notification.getId();

        assertTrue(
                workingHoursRepository
                        .existsById(workingHoursId));

        assertTrue(
                notificationRepository
                        .existsById(notificationId));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        assertFalse(
                workingHoursRepository
                        .existsById(workingHoursId));

        assertFalse(
                notificationRepository
                        .existsById(notificationId));
    }
}