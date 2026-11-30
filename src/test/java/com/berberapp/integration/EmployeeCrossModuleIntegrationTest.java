package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;

import com.berberapp.entity.*;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.repository.*;
import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeCrossModuleIntegrationTest
        extends BaseIntegrationTest {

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
    private EmployeeWorkingHoursRepository
            workingHoursRepository;

    @Autowired
    private EmployeeLeaveRepository leaveRepository;

    @Autowired
    private EmployeeServiceAssignmentRepository
            assignmentRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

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

    private static final String CUSTOMER_URL =
            "/api/customer/appointments";

    private static final String OWNER_EMPLOYEE_URL =
            "/api/owner/employees";

    private static final String OWNER_SERVICE_URL =
            "/api/owner/services";

    private static final String EMPLOYEE_URL =
            "/api/employee";

    private static final String EMPLOYEE_NAME =
            "Mehmet Yilmaz";

    private static final String EMPLOYEE_PHONE =
            "05551234567";

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User customer;

    private User employeeAccount;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private String ownerToken;

    private String customerToken;

    private String employeeToken;

    private LocalDateTime appointmentStart;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Test Isletme Sahibi",
                "BARBER_OWNER");

        customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        employeeAccount = createUser(
                EMPLOYEE_NAME,
                "EMPLOYEE");

        shop = createShop();

        employee = createEmployee();

        service = createService();

        assignService();

        appointmentStart = LocalDate
                .now(ZONE_ID)
                .plusDays(3)
                .atTime(10, 0);

        ownerToken = createToken(owner);

        customerToken = createToken(customer);

        employeeToken = createToken(employeeAccount);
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

        user.setPhone(EMPLOYEE_PHONE);

        user.setPassword(
                passwordEncoder.encode(
                        "TestPassword123!"));

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE TOKEN
    // ==========================================

    private String createToken(User user) {

        return "Bearer "
                + jwtService.generateToken(user);
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Cross Module Barber");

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

        newEmployee.setName(EMPLOYEE_NAME);

        newEmployee.setPhone(EMPLOYEE_PHONE);

        newEmployee.setSpecialization("Sac Kesimi");

        newEmployee.setDescription("Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(shop);

        newEmployee.setUser(employeeAccount);

        return employeeRepository
                .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================

    private BarberService createService() {

        BarberService newService =
                new BarberService();

        newService.setName("Sac Kesimi");

        newService.setDescription("Standart hizmet");

        newService.setPrice(
                new BigDecimal("350.00"));

        newService.setDurationMinutes(30);

        newService.setActive(true);

        newService.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(newService);
    }

    // ==========================================
    // HELPER: ASSIGN SERVICE
    // ==========================================

    private void assignService() {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(employee);

        assignment.setService(service);

        assignmentRepository
                .saveAndFlush(assignment);
    }

    // ==========================================
    // HELPER: PATHS
    // ==========================================

    private String employeePath() {

        return OWNER_EMPLOYEE_URL
                + "/"
                + employee.getId();
    }

    private String workingHoursPath() {

        return employeePath()
                + "/working-hours";
    }

    private String leavePath() {

        return employeePath()
                + "/leaves";
    }

    private String assignmentPath() {

        return employeePath()
                + "/services/"
                + service.getId();
    }

    // ==========================================
    // HELPER: CLEAR PERSISTENCE CONTEXT
    // ==========================================

    private void refreshDatabaseState() {

        entityManager.flush();

        entityManager.clear();
    }

    // ==========================================
    // HELPER: SAVE WORKING HOURS
    // ==========================================

    private ResultActions saveWorkingHours(
            String startTime,
            String endTime,
            boolean workingDay)
            throws Exception {

        String json = """
                {
                    "dayOfWeek": "%s",
                    "startTime": "%s",
                    "endTime": "%s",
                    "workingDay": %s
                }
                """.formatted(
                        appointmentStart.getDayOfWeek(),
                        startTime,
                        endTime,
                        workingDay);

        return mockMvc.perform(

                put(workingHoursPath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json));
    }

    // ==========================================
    // HELPER: CONFIGURE WORKING HOURS
    // ==========================================

    private void configureWorkingHours()
            throws Exception {

        saveWorkingHours(
                "09:00:00",
                "18:00:00",
                true)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.workingDay")
                            .value(true));
    }

    // ==========================================
    // HELPER: RELOAD WORKING HOURS
    // ==========================================

    private EmployeeWorkingHours reloadWorkingHours() {

        refreshDatabaseState();

        return workingHoursRepository

                .findByEmployeeIdAndDayOfWeek(
                        employee.getId(),
                        appointmentStart.getDayOfWeek())

                .orElseThrow();
    }

    // ==========================================
    // HELPER: APPOINTMENT REQUEST
    // ==========================================

    private ResultActions appointmentRequest(
            LocalDateTime startDateTime)
            throws Exception {

        String json = """
                {
                    "employeeId": %d,
                    "serviceId": %d,
                    "startDateTime": "%s",
                    "customerNote": "Cross module test"
                }
                """.formatted(
                        employee.getId(),
                        service.getId(),
                        startDateTime);

        return mockMvc.perform(

                post(CUSTOMER_URL)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            customerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json));
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT
    // ==========================================

    private Long createAppointment()
            throws Exception {

        MvcResult result =
                appointmentRequest(appointmentStart)

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.status")
                            .value("PENDING"))

                .andReturn();

        return extractId(result);
    }

    // ==========================================
    // HELPER: CREATE ACTIVE APPOINTMENT
    // ==========================================

    private Long createActiveAppointment()
            throws Exception {

        configureWorkingHours();

        Long appointmentId =
                createAppointment();

        mockMvc.perform(

                patch("/api/owner/appointments/"
                        + appointmentId
                        + "/confirm")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CONFIRMED"));

        return appointmentId;
    }

    // ==========================================
    // HELPER: EXTRACT ID
    // ==========================================

    private Long extractId(MvcResult result)
            throws Exception {

        Number id = JsonPath.read(
                result.getResponse()
                    .getContentAsString(),
                "$.id");

        return id.longValue();
    }

    // ==========================================
    // HELPER: CANCEL APPOINTMENT
    // ==========================================

    private void cancelAppointment(
            Long appointmentId)
            throws Exception {

        String json = """
                {
                    "reason": "Test iptal islemi"
                }
                """;

        mockMvc.perform(

                patch(CUSTOMER_URL
                        + "/"
                        + appointmentId
                        + "/cancel")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            customerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CANCELLED"));
    }

    // ==========================================
    // HELPER: ASSERT APPOINTMENT STATUS
    // ==========================================

    private void assertAppointmentStatus(
            Long appointmentId,
            AppointmentStatus expectedStatus) {

        refreshDatabaseState();

        Appointment appointment =
                appointmentRepository
                    .findById(appointmentId)
                    .orElseThrow();

        assertEquals(
                expectedStatus,
                appointment.getStatus());
    }

    // ==========================================
    // HELPER: LEAVE JSON
    // ==========================================

    private String leaveJson(
            LocalDateTime start,
            LocalDateTime end) {

        return """
                {
                    "leaveType": "HOURLY_LEAVE",
                    "startDateTime": "%s",
                    "endDateTime": "%s",
                    "reason": "Test izin kaydi"
                }
                """.formatted(start, end);
    }

    // ==========================================
    // HELPER: CREATE LEAVE REQUEST
    // ==========================================

    private ResultActions createLeaveRequest(
            LocalDateTime start,
            LocalDateTime end)
            throws Exception {

        return mockMvc.perform(

                post(leavePath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(leaveJson(start, end)));
    }

    // ==========================================
    // HELPER: CREATE LEAVE
    // ==========================================

    private Long createLeave(
            LocalDateTime start,
            LocalDateTime end)
            throws Exception {

        MvcResult result =
                createLeaveRequest(start, end)

                .andExpect(status().isCreated())

                .andReturn();

        return extractId(result);
    }

    // ==========================================
    // HELPER: UPDATE LEAVE
    // ==========================================

    private ResultActions updateLeave(
            Long leaveId,
            LocalDateTime start,
            LocalDateTime end)
            throws Exception {

        return mockMvc.perform(

                put(leavePath()
                        + "/"
                        + leaveId)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(leaveJson(start, end)));
    }

    // ==========================================
    // HELPER: DELETE LEAVE
    // ==========================================

    private void deleteLeave(Long leaveId)
            throws Exception {

        mockMvc.perform(

                delete(leavePath()
                        + "/"
                        + leaveId)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken))

                .andExpect(status().isNoContent());
    }

    // ==========================================
    // HELPER: REMOVE SERVICE ASSIGNMENT
    // ==========================================

    private ResultActions removeAssignment()
            throws Exception {

        return mockMvc.perform(

                delete(assignmentPath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken));
    }

    // ==========================================
    // HELPER: NOTIFICATION COUNT
    // ==========================================

    private long countNotifications(
            NotificationType type) {

        return notificationService

                .getNotifications(
                        employeeAccount.getEmail(),
                        0,
                        100)

                .getContent()

                .stream()

                .filter(notification ->
                        notification.getType() == type)

                .count();
    }

    // ==========================================
    // HELPER: ASSERT BOOKING REJECTED
    // ==========================================

    private void assertBookingRejected(
            LocalDateTime startDateTime)
            throws Exception {

        long before = appointmentRepository.count();

        appointmentRequest(startDateTime)

                .andExpect(result -> {

                    int status = result
                            .getResponse()
                            .getStatus();

                    assertTrue(
                            status == 400 || status == 409,
                            "Beklenmeyen HTTP kodu: "
                                    + status);
                });

        refreshDatabaseState();

        assertEquals(
                before,
                appointmentRepository.count());
    }

    // ==========================================
    // TEST 01
    // WORKING HOURS ENABLE BOOKING
    // ==========================================

    @Test
    void shouldAllowBookingAfterWorkingHoursConfigured()
            throws Exception {

        assertTrue(

                workingHoursRepository

                    .findByEmployeeIdAndDayOfWeek(
                            employee.getId(),
                            appointmentStart.getDayOfWeek())

                    .isEmpty());

        configureWorkingHours();

        Long appointmentId =
                createAppointment();

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.PENDING);

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_WORKING_HOURS_UPDATED));

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .APPOINTMENT_CREATED));
    }

    // ==========================================
    // TEST 02
    // BOOKING OUTSIDE WORKING HOURS
    // ==========================================

    @Test
    void shouldRejectBookingOutsideWorkingHours()
            throws Exception {

        configureWorkingHours();

        LocalDateTime outsideWorkingHours =
                appointmentStart
                    .toLocalDate()
                    .atTime(8, 0);

        assertBookingRejected(
                outsideWorkingHours);

        assertEquals(
                0L,
                countNotifications(
                        NotificationType
                            .APPOINTMENT_CREATED));
    }

    // ==========================================
    // TEST 03
    // BOOKING DURING LEAVE
    // ==========================================

    @Test
    void shouldRejectBookingDuringEmployeeLeave()
            throws Exception {

        configureWorkingHours();

        Long leaveId = createLeave(
                appointmentStart.minusMinutes(30),
                appointmentStart.plusHours(1));

        assertBookingRejected(
                appointmentStart);

        assertTrue(
                leaveRepository.existsById(leaveId));

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_LEAVE_CREATED));

        assertEquals(
                0L,
                countNotifications(
                        NotificationType
                            .APPOINTMENT_CREATED));
    }

    // ==========================================
    // TEST 04
    // ACTIVE APPOINTMENT BLOCKS LEAVE CREATION
    // ==========================================

    @Test
    void shouldRejectLeaveOverlappingActiveAppointment()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        long before = leaveRepository.count();

        createLeaveRequest(
                appointmentStart.minusMinutes(15),
                appointmentStart.plusHours(1))

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "LEAVE_APPOINTMENT_CONFLICT"));

        refreshDatabaseState();

        assertEquals(
                before,
                leaveRepository.count());

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        assertEquals(
                0L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_LEAVE_CREATED));
    }

    // ==========================================
    // TEST 05
    // ACTIVE APPOINTMENT BLOCKS LEAVE UPDATE
    // ==========================================

    @Test
    void shouldRejectLeaveUpdateOverlappingAppointment()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        LocalDateTime originalStart =
                appointmentStart.plusHours(2);

        LocalDateTime originalEnd =
                appointmentStart.plusHours(3);

        Long leaveId = createLeave(
                originalStart,
                originalEnd);

        updateLeave(
                leaveId,
                appointmentStart,
                appointmentStart.plusHours(1))

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "LEAVE_APPOINTMENT_CONFLICT"));

        refreshDatabaseState();

        EmployeeLeave leave =
                leaveRepository
                    .findById(leaveId)
                    .orElseThrow();

        assertEquals(
                originalStart,
                leave.getStartDateTime());

        assertEquals(
                originalEnd,
                leave.getEndDateTime());

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        assertEquals(
                0L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_LEAVE_UPDATED));
    }

    // ==========================================
    // TEST 06
    // LEAVE DELETION REOPENS BOOKING
    // ==========================================

    @Test
    void shouldAllowBookingAfterLeaveDeleted()
            throws Exception {

        configureWorkingHours();

        Long leaveId = createLeave(
                appointmentStart,
                appointmentStart.plusHours(1));

        assertBookingRejected(
                appointmentStart);

        deleteLeave(leaveId);

        refreshDatabaseState();

        assertFalse(
                leaveRepository.existsById(leaveId));

        Long appointmentId =
                createAppointment();

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.PENDING);

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_LEAVE_DELETED));
    }

    // ==========================================
    // TEST 07
    // APPOINTMENT BLOCKS WORKING HOURS CHANGE
    // ==========================================

    @Test
    void shouldRejectWorkingHoursConflictingWithAppointment()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        saveWorkingHours(
                "11:00:00",
                "18:00:00",
                true)

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "APPOINTMENT_SCHEDULE_CONFLICT"));

        EmployeeWorkingHours hours =
                reloadWorkingHours();

        assertTrue(hours.isWorkingDay());

        assertEquals(
                LocalTime.of(9, 0),
                hours.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                hours.getEndTime());

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        // Sadece ilk mesai tanimlama bildirimi.

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_WORKING_HOURS_UPDATED));
    }

    // ==========================================
    // TEST 08
    // ACTIVE APPOINTMENT BLOCKS EMPLOYEE DEACTIVATION
    // ==========================================

    @Test
    void shouldRejectEmployeeDeactivationWithActiveAppointment()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        long tokenVersion =
                employeeAccount.getTokenVersion();

        mockMvc.perform(

                patch(employeePath()
                        + "/deactivate")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken))

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "ACTIVE_APPOINTMENTS_EXIST"));

        refreshDatabaseState();

        Employee savedEmployee =
                employeeRepository
                    .findById(employee.getId())
                    .orElseThrow();

        User savedAccount =
                userRepository
                    .findById(employeeAccount.getId())
                    .orElseThrow();

        assertTrue(savedEmployee.isActive());

        assertTrue(savedAccount.isActive());

        assertEquals(
                tokenVersion,
                savedAccount.getTokenVersion());

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        mockMvc.perform(

                get(EMPLOYEE_URL + "/profile")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk());
    }

    // ==========================================
    // TEST 09
    // ACTIVE APPOINTMENT BLOCKS SERVICE DEACTIVATION
    // ==========================================

    @Test
    void shouldRejectServiceDeactivationWithActiveAppointment()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        mockMvc.perform(

                patch(OWNER_SERVICE_URL
                        + "/"
                        + service.getId()
                        + "/deactivate")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken))

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "ACTIVE_APPOINTMENTS_EXIST"));

        refreshDatabaseState();

        BarberService savedService =
                barberServiceRepository
                    .findById(service.getId())
                    .orElseThrow();

        assertTrue(savedService.isActive());

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // TEST 10
    // ACTIVE APPOINTMENT BLOCKS ASSIGNMENT REMOVAL
    // ==========================================

    @Test
    void shouldRejectAssignmentRemovalWithActiveAppointment()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        removeAssignment()

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "ACTIVE_APPOINTMENTS_EXIST"));

        refreshDatabaseState();

        assertTrue(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            employee.getId(),
                            service.getId()));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        assertEquals(
                0L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_SERVICE_REMOVED));
    }

    // ==========================================
    // TEST 11
    // CANCELLATION ALLOWS LEAVE CREATION
    // ==========================================

    @Test
    void shouldAllowLeaveAfterAppointmentCancelled()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        cancelAppointment(appointmentId);

        Long leaveId = createLeave(
                appointmentStart.minusMinutes(15),
                appointmentStart.plusHours(1));

        refreshDatabaseState();

        assertTrue(
                leaveRepository.existsById(leaveId));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CANCELLED);

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_LEAVE_CREATED));

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .APPOINTMENT_CANCELLED_BY_CUSTOMER));
    }

    // ==========================================
    // TEST 12
    // CANCELLATION ALLOWS WORKING HOURS CHANGE
    // ==========================================

    @Test
    void shouldAllowWorkingHoursChangeAfterCancellation()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        cancelAppointment(appointmentId);

        saveWorkingHours(
                "11:00:00",
                "18:00:00",
                true)

                .andExpect(status().isOk());

        EmployeeWorkingHours hours =
                reloadWorkingHours();

        assertEquals(
                LocalTime.of(11, 0),
                hours.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                hours.getEndTime());

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CANCELLED);

        assertEquals(
                2L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_WORKING_HOURS_UPDATED));

        // Eski mesai saatinde yeni randevu alinamaz.

        assertBookingRejected(
                appointmentStart);
    }

    // ==========================================
    // TEST 13
    // CANCELLATION ALLOWS ASSIGNMENT REMOVAL
    // ==========================================

    @Test
    void shouldAllowAssignmentRemovalAfterCancellation()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        cancelAppointment(appointmentId);

        removeAssignment()

                .andExpect(status().isNoContent());

        refreshDatabaseState();

        assertFalse(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            employee.getId(),
                            service.getId()));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CANCELLED);

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_SERVICE_REMOVED));

        mockMvc.perform(

                get(EMPLOYEE_URL + "/services")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.length()")
                            .value(0));
    }

    // ==========================================
    // TEST 14
    // FAILED OPERATIONS PRESERVE DATA
    // ==========================================

    @Test
    void shouldPreserveDataAndNotificationsAfterFailedOperations()
            throws Exception {

        Long appointmentId =
                createActiveAppointment();

        long leaveCountBefore =
                leaveRepository.count();

        long notificationCountBefore =
                notificationService

                    .getUnreadCount(
                            employeeAccount.getEmail())

                    .getUnreadCount();

        // 1. Cakisan izin.

        createLeaveRequest(
                appointmentStart,
                appointmentStart.plusHours(1))

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "LEAVE_APPOINTMENT_CONFLICT"));

        // 2. Randevunun oldugu gunu kapatma.

        saveWorkingHours(
                "09:00:00",
                "18:00:00",
                false)

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "APPOINTMENT_SCHEDULE_CONFLICT"));

        // 3. Hizmet eslestirmesini kaldirma.

        removeAssignment()

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "ACTIVE_APPOINTMENTS_EXIST"));

        refreshDatabaseState();

        assertEquals(
                leaveCountBefore,
                leaveRepository.count());

        EmployeeWorkingHours hours =
                reloadWorkingHours();

        assertTrue(hours.isWorkingDay());

        assertEquals(
                LocalTime.of(9, 0),
                hours.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                hours.getEndTime());

        assertTrue(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            employee.getId(),
                            service.getId()));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        long notificationCountAfter =
                notificationService

                    .getUnreadCount(
                            employeeAccount.getEmail())

                    .getUnreadCount();

        assertEquals(
                notificationCountBefore,
                notificationCountAfter);
    }

    // ==========================================
    // TEST 15
    // PROFILE SYNCHRONIZATION ACROSS MODULES
    // ==========================================

    @Test
    void shouldSynchronizeProfileAcrossEmployeeModules()
            throws Exception {

        String updatedName =
                "Mehmet Kaya";

        String updatedPhone =
                "05559876543";

        String updatedSpecialization =
                "Profesyonel Sac Kesimi";

        long originalVersion =
                employeeAccount.getTokenVersion();

        String json = """
                {
                    "name": "%s",
                    "phone": "%s",
                    "specialization": "%s",
                    "description": "Guncellenmis profil"
                }
                """.formatted(
                        updatedName,
                        updatedPhone,
                        updatedSpecialization);

        // Isletme sahibi calisani gunceller.

        mockMvc.perform(

                put(employeePath())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.name")
                            .value(updatedName))

                .andExpect(
                        jsonPath("$.phone")
                            .value(updatedPhone));

        refreshDatabaseState();

        Employee savedEmployee =
                employeeRepository

                    .findById(employee.getId())

                    .orElseThrow();

        User savedAccount =
                userRepository

                    .findById(employeeAccount.getId())

                    .orElseThrow();

        // Employee tablosu guncellendi.

        assertEquals(
                updatedName,
                savedEmployee.getName());

        assertEquals(
                updatedPhone,
                savedEmployee.getPhone());

        assertEquals(
                updatedSpecialization,
                savedEmployee.getSpecialization());

        // User tablosu senkronize edildi.

        assertEquals(
                updatedName,
                savedAccount.getName());

        assertEquals(
                updatedPhone,
                savedAccount.getPhone());

        // Profil guncellemesi JWT iptal etmemeli.

        assertEquals(
                originalVersion,
                savedAccount.getTokenVersion());

        // Calisan eski token ile yeni profili gorur.

        mockMvc.perform(

                get(EMPLOYEE_URL + "/profile")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.name")
                            .value(updatedName))

                .andExpect(
                        jsonPath("$.phone")
                            .value(updatedPhone));

        // Dashboard yeni calisan adini gosterir.

        MvcResult dashboardResult = mockMvc.perform(

                get(EMPLOYEE_URL + "/dashboard")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andReturn();

        String dashboardJson =
                dashboardResult
                    .getResponse()
                    .getContentAsString();

        java.util.List<String> employeeNames =
                JsonPath.read(
                        dashboardJson,
                        "$..employeeName");

        assertTrue(
                employeeNames.contains(updatedName));

        // Profil bildirimi olusur.

        assertEquals(
                1L,
                countNotifications(
                        NotificationType
                            .EMPLOYEE_PROFILE_UPDATED));

        mockMvc.perform(

                get("/api/notifications/unread-count")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.unreadCount")
                            .value(1));
    }
}