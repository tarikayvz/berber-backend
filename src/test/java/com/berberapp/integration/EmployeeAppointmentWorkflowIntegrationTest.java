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

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeAppointmentWorkflowIntegrationTest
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
    private EmployeeServiceAssignmentRepository
            assignmentRepository;

    @Autowired
    private EmployeeWorkingHoursRepository
            workingHoursRepository;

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

    private static final BigDecimal SERVICE_PRICE =
            new BigDecimal("350.00");

    private static final int SERVICE_DURATION = 30;

    private static final String SERVICE_NAME =
            "Sac Kesimi";

    private static final String CUSTOMER_NOTE =
            "Kisa sac kesimi istiyorum.";

    private static final String CANCEL_REASON =
            "Plan degisikligi nedeniyle.";

    private static final String REJECT_REASON =
            "Randevu kabul edilemiyor.";

    private static final String CUSTOMER_URL =
            "/api/customer/appointments";

    private static final String OWNER_URL =
            "/api/owner/appointments";

    private static final String EMPLOYEE_URL =
            "/api/employee/appointments";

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
                "Mehmet Yilmaz",
                "EMPLOYEE");

        shop = createShop();

        employee = createEmployee();

        service = createService();

        assignService();

        appointmentStart = LocalDate
                .now(ZONE_ID)
                .plusDays(2)
                .atTime(10, 0);

        createWorkingHours();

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

        user.setPhone("05551234567");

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

        barberShop.setName(
                "Workflow Test Barber");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress(
                "Test Mahallesi No 10");

        barberShop.setPhone("05550001122");

        barberShop.setDescription(
                "Workflow test isletmesi");

        barberShop.setOwner(owner);

        return barberShopRepository
                .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee() {

        Employee newEmployee = new Employee();

        newEmployee.setName(
                employeeAccount.getName());

        newEmployee.setPhone(
                employeeAccount.getPhone());

        newEmployee.setSpecialization(
                "Sac Kesimi");

        newEmployee.setDescription(
                "Workflow test calisani");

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

        newService.setName(SERVICE_NAME);

        newService.setDescription(
                "Standart sac kesimi");

        newService.setPrice(SERVICE_PRICE);

        newService.setDurationMinutes(
                SERVICE_DURATION);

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
    // HELPER: WORKING HOURS
    // ==========================================

    private void createWorkingHours() {

        EmployeeWorkingHours workingHours =
                new EmployeeWorkingHours();

        workingHours.setEmployee(employee);

        workingHours.setDayOfWeek(
                appointmentStart.getDayOfWeek());

        workingHours.setWorkingDay(true);

        workingHours.setStartTime(
                LocalTime.of(9, 0));

        workingHours.setEndTime(
                LocalTime.of(18, 0));

        workingHoursRepository
                .saveAndFlush(workingHours);
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT THROUGH API
    // ==========================================

    private Long createAppointment()
            throws Exception {

        String json = """
                {
                    "employeeId": %d,
                    "serviceId": %d,
                    "startDateTime": "%s",
                    "customerNote": "%s"
                }
                """.formatted(
                        employee.getId(),
                        service.getId(),
                        appointmentStart,
                        CUSTOMER_NOTE);

        MvcResult result = mockMvc.perform(

                post(CUSTOMER_URL)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            customerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.status")
                            .value("PENDING"))

                .andExpect(
                        jsonPath("$.serviceName")
                            .value(SERVICE_NAME))

                .andExpect(
                        jsonPath("$.totalPrice")
                            .value(350.0))

                .andExpect(
                        jsonPath("$.durationMinutes")
                            .value(SERVICE_DURATION))

                .andReturn();

        Number id = JsonPath.read(
                result.getResponse()
                        .getContentAsString(),
                "$.id");

        return id.longValue();
    }

    // ==========================================
    // HELPER: RELOAD APPOINTMENT
    // ==========================================

    private Appointment reloadAppointment(
            Long appointmentId) {

        entityManager.flush();

        entityManager.clear();

        return appointmentRepository
                .findById(appointmentId)
                .orElseThrow();
    }

    // ==========================================
    // HELPER: ASSERT DATABASE STATUS
    // ==========================================

    private void assertAppointmentStatus(
            Long appointmentId,
            AppointmentStatus expectedStatus) {

        Appointment appointment =
                reloadAppointment(appointmentId);

        assertEquals(
                expectedStatus,
                appointment.getStatus());
    }

    // ==========================================
    // HELPER: EMPLOYEE APPOINTMENT DETAIL
    // ==========================================

    private ResultActions employeeAppointment(
            Long appointmentId)
            throws Exception {

        return mockMvc.perform(

                get(EMPLOYEE_URL
                        + "/"
                        + appointmentId)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken));
    }

    // ==========================================
    // HELPER: CUSTOMER APPOINTMENT DETAIL
    // ==========================================

    private ResultActions customerAppointment(
            Long appointmentId)
            throws Exception {

        return mockMvc.perform(

                get(CUSTOMER_URL
                        + "/"
                        + appointmentId)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            customerToken));
    }

    // ==========================================
    // HELPER: OWNER STATUS ACTION
    // ==========================================

    private ResultActions ownerAction(
            Long appointmentId,
            String action)
            throws Exception {

        return mockMvc.perform(

                patch(OWNER_URL
                        + "/"
                        + appointmentId
                        + "/"
                        + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken));
    }

    // ==========================================
    // HELPER: EMPLOYEE STATUS ACTION
    // ==========================================

    private ResultActions employeeAction(
            Long appointmentId,
            String action)
            throws Exception {

        return mockMvc.perform(

                patch(EMPLOYEE_URL
                        + "/"
                        + appointmentId
                        + "/"
                        + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken));
    }

    // ==========================================
    // HELPER: CONFIRM APPOINTMENT
    // ==========================================

    private void confirmAppointment(
            Long appointmentId)
            throws Exception {

        ownerAction(
                appointmentId,
                "confirm")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CONFIRMED"));
    }

    // ==========================================
    // HELPER: CREATE CONFIRMED APPOINTMENT
    // ==========================================

    private Long createConfirmedAppointment()
            throws Exception {

        Long appointmentId =
                createAppointment();

        confirmAppointment(appointmentId);

        return appointmentId;
    }

    // ==========================================
    // HELPER: MOVE APPOINTMENT TIME
    // ==========================================

    private void moveAppointmentTime(
            Long appointmentId,
            LocalDateTime startDateTime) {

        Appointment appointment =
                reloadAppointment(appointmentId);

        appointment.setStartDateTime(
                startDateTime);

        appointment.setEndDateTime(
                startDateTime.plusMinutes(
                        appointment.getDurationMinutes()));

        appointmentRepository
                .saveAndFlush(appointment);

        entityManager.clear();
    }

    // ==========================================
    // HELPER: MAKE APPOINTMENT STARTABLE
    // ==========================================

    private void makeAppointmentStartable(
            Long appointmentId) {

        LocalDateTime start =
                LocalDateTime.now(ZONE_ID)
                    .minusMinutes(5);

        moveAppointmentTime(
                appointmentId,
                start);
    }

    // ==========================================
    // HELPER: MAKE APPOINTMENT EXPIRED
    // ==========================================

    private void makeAppointmentExpired(
            Long appointmentId) {

        LocalDateTime start =
                LocalDateTime.now(ZONE_ID)
                    .minusHours(2);

        moveAppointmentTime(
                appointmentId,
                start);
    }

    // ==========================================
    // HELPER: START APPOINTMENT
    // ==========================================

    private void startAppointment(
            Long appointmentId)
            throws Exception {

        makeAppointmentStartable(
                appointmentId);

        employeeAction(
                appointmentId,
                "start")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("IN_PROGRESS"));
    }

    // ==========================================
    // HELPER: COMPLETE APPOINTMENT
    // ==========================================

    private void completeAppointment(
            Long appointmentId)
            throws Exception {

        employeeAction(
                appointmentId,
                "complete")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("COMPLETED"));
    }

    // ==========================================
    // HELPER: COMPLETE WORKFLOW
    // ==========================================

    private Long completeAppointmentWorkflow()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        startAppointment(appointmentId);

        completeAppointment(appointmentId);

        return appointmentId;
    }

    // ==========================================
    // HELPER: ACTION WITH REASON
    // ==========================================

    private ResultActions actionWithReason(
            String baseUrl,
            Long appointmentId,
            String action,
            String token,
            String reason)
            throws Exception {

        String json = """
                {
                    "reason": "%s"
                }
                """.formatted(reason);

        return mockMvc.perform(

                patch(baseUrl
                        + "/"
                        + appointmentId
                        + "/"
                        + action)

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            token)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json));
    }

    // ==========================================
    // HELPER: COUNT NOTIFICATIONS
    // ==========================================

    private long countNotifications(
            User recipient,
            NotificationType type,
            Long appointmentId) {

        return notificationService
                .getNotifications(
                        recipient.getEmail(),
                        0,
                        100)

                .getContent()

                .stream()

                .filter(notification ->
                        notification.getType() == type)

                .filter(notification ->
                        appointmentId.equals(
                                notification.getReferenceId()))

                .count();
    }

    // ==========================================
    // TEST 01
    // CUSTOMER CREATES APPOINTMENT
    // ==========================================

    @Test
    void shouldCreateAppointmentForEmployee()
            throws Exception {

        Long appointmentId =
                createAppointment();

        Appointment appointment =
                reloadAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.PENDING,
                appointment.getStatus());

        assertEquals(
                customer.getId(),
                appointment.getCustomer().getId());

        assertEquals(
                employee.getId(),
                appointment.getEmployee().getId());

        assertEquals(
                shop.getId(),
                appointment.getBarberShop().getId());

        assertEquals(
                service.getId(),
                appointment.getService().getId());

        assertEquals(
                SERVICE_NAME,
                appointment.getServiceName());

        assertEquals(
                0,
                SERVICE_PRICE.compareTo(
                        appointment.getTotalPrice()));

        assertEquals(
                SERVICE_DURATION,
                appointment.getDurationMinutes());

        assertEquals(
                appointmentStart,
                appointment.getStartDateTime());

        assertEquals(
                appointmentStart.plusMinutes(
                        SERVICE_DURATION),
                appointment.getEndDateTime());

        assertEquals(
                CUSTOMER_NOTE,
                appointment.getCustomerNote());
    }

    // ==========================================
    // TEST 02
    // EMPLOYEE VIEWS NEW APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowEmployeeToViewNewAppointment()
            throws Exception {

        Long appointmentId =
                createAppointment();

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id")
                            .value(appointmentId))

                .andExpect(
                        jsonPath("$.employeeId")
                            .value(employee.getId()))

                .andExpect(
                        jsonPath("$.customerName")
                            .value(customer.getName()))

                .andExpect(
                        jsonPath("$.serviceName")
                            .value(SERVICE_NAME))

                .andExpect(
                        jsonPath("$.status")
                            .value("PENDING"))

                .andExpect(
                        jsonPath("$.customerNote")
                            .value(CUSTOMER_NOTE));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.PENDING);
    }

    // ==========================================
    // TEST 03
    // OWNER CONFIRMS APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowOwnerToConfirmAppointment()
            throws Exception {

        Long appointmentId =
                createAppointment();

        confirmAppointment(appointmentId);

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        customerAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CONFIRMED"));
    }

    // ==========================================
    // TEST 04
    // EMPLOYEE VIEWS CONFIRMED APPOINTMENT
    // ==========================================

    @Test
    void shouldShowConfirmedAppointmentToEmployee()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CONFIRMED"));

        mockMvc.perform(

                get(EMPLOYEE_URL + "/upcoming")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken)

                    .param("limit", "10"))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$[0].id")
                            .value(appointmentId))

                .andExpect(
                        jsonPath("$[0].status")
                            .value("CONFIRMED"));
    }

    // ==========================================
    // TEST 05
    // PREVENT EARLY APPOINTMENT START
    // ==========================================

    @Test
    void shouldRejectStartingAppointmentTooEarly()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        employeeAction(
                appointmentId,
                "start")

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "APPOINTMENT_NOT_STARTED"));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        assertEquals(
                0L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_STARTED,
                        appointmentId));
    }

    // ==========================================
    // TEST 06
    // EMPLOYEE STARTS APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowEmployeeToStartAppointment()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        startAppointment(appointmentId);

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.IN_PROGRESS);

        customerAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("IN_PROGRESS"));

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_STARTED,
                        appointmentId));
    }

    // ==========================================
    // TEST 07
    // EMPLOYEE COMPLETES APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowEmployeeToCompleteAppointment()
            throws Exception {

        Long appointmentId =
                completeAppointmentWorkflow();

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.COMPLETED);

        customerAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("COMPLETED"));

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("COMPLETED"));

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_COMPLETED,
                        appointmentId));
    }

    // ==========================================
    // TEST 08
    // COMPLETED APPOINTMENT CANNOT RESTART
    // ==========================================

    @Test
    void shouldRejectRestartingCompletedAppointment()
            throws Exception {

        Long appointmentId =
                completeAppointmentWorkflow();

        employeeAction(
                appointmentId,
                "start")

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value(
                                "INVALID_STATUS_TRANSITION"));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.COMPLETED);

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_STARTED,
                        appointmentId));

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_COMPLETED,
                        appointmentId));
    }

    // ==========================================
    // TEST 09
    // CUSTOMER CANCELS APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowCustomerToCancelAppointment()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        actionWithReason(
                CUSTOMER_URL,
                appointmentId,
                "cancel",
                customerToken,
                CANCEL_REASON)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CANCELLED"));

        Appointment appointment =
                reloadAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.CANCELLED,
                appointment.getStatus());

        assertEquals(
                CANCEL_REASON,
                appointment.getCancellationReason());

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CANCELLED"));

        assertEquals(
                1L,
                countNotifications(
                        employeeAccount,
                        NotificationType
                            .APPOINTMENT_CANCELLED_BY_CUSTOMER,
                        appointmentId));

        assertEquals(
                1L,
                countNotifications(
                        owner,
                        NotificationType
                            .APPOINTMENT_CANCELLED_BY_CUSTOMER,
                        appointmentId));
    }

    // ==========================================
    // TEST 10
    // OWNER CANCELS APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowOwnerToCancelAppointment()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        actionWithReason(
                OWNER_URL,
                appointmentId,
                "cancel",
                ownerToken,
                CANCEL_REASON)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CANCELLED"));

        Appointment appointment =
                reloadAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.CANCELLED,
                appointment.getStatus());

        assertEquals(
                CANCEL_REASON,
                appointment.getCancellationReason());

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("CANCELLED"));

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType
                            .APPOINTMENT_CANCELLED_BY_OWNER,
                        appointmentId));

        assertEquals(
                1L,
                countNotifications(
                        employeeAccount,
                        NotificationType
                            .APPOINTMENT_CANCELLED_BY_OWNER,
                        appointmentId));
    }

    // ==========================================
    // TEST 11
    // OWNER REJECTS APPOINTMENT
    // ==========================================

    @Test
    void shouldAllowOwnerToRejectAppointment()
            throws Exception {

        Long appointmentId =
                createAppointment();

        actionWithReason(
                OWNER_URL,
                appointmentId,
                "reject",
                ownerToken,
                REJECT_REASON)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("REJECTED"));

        Appointment appointment =
                reloadAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.REJECTED,
                appointment.getStatus());

        assertEquals(
                REJECT_REASON,
                appointment.getCancellationReason());

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("REJECTED"));

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_REJECTED,
                        appointmentId));

        assertEquals(
                1L,
                countNotifications(
                        employeeAccount,
                        NotificationType.APPOINTMENT_REJECTED,
                        appointmentId));
    }

    // ==========================================
    // TEST 12
    // EMPLOYEE MARKS APPOINTMENT NO_SHOW
    // ==========================================

    @Test
    void shouldAllowEmployeeToMarkExpiredAppointmentNoShow()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        // Bitis saati gelmeden NO_SHOW yapilamaz.

        employeeAction(
                appointmentId,
                "no-show")

                .andExpect(status().isConflict())

                .andExpect(
                        jsonPath("$.code")
                            .value("APPOINTMENT_NOT_ENDED"));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.CONFIRMED);

        makeAppointmentExpired(
                appointmentId);

        employeeAction(
                appointmentId,
                "no-show")

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("NO_SHOW"));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.NO_SHOW);

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_NO_SHOW,
                        appointmentId));

        // Calisan kendi yaptigi islem icin
        // bildirim almamalidir.

        assertEquals(
                0L,
                countNotifications(
                        employeeAccount,
                        NotificationType.APPOINTMENT_NO_SHOW,
                        appointmentId));
    }

    // ==========================================
    // TEST 13
    // DASHBOARD REFLECTS COMPLETED APPOINTMENT
    // ==========================================

    @Test
    void shouldReflectCompletedAppointmentInDashboard()
            throws Exception {

        Long appointmentId =
                completeAppointmentWorkflow();

        // Gece yarisi tarih degisimi nedeniyle
        // gunluk istatistik testi bozulmasin.
        // Tamamlanan test kaydini bugune sabitle.

        LocalDateTime todayStart =
                LocalDate.now(ZONE_ID)
                    .atTime(0, 0);

        moveAppointmentTime(
                appointmentId,
                todayStart);

        mockMvc.perform(

                get("/api/employee/dashboard/daily")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            employeeToken))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$..totalAppointments")
                            .value(
                                org.hamcrest.Matchers
                                    .hasItem(1)))

                .andExpect(
                        jsonPath("$..completedAppointments")
                            .value(
                                org.hamcrest.Matchers
                                    .hasItem(1)))

                .andExpect(
                        jsonPath("$..pendingAppointments")
                            .value(
                                org.hamcrest.Matchers
                                    .hasItem(0)))

                .andExpect(
                        jsonPath("$..inProgressAppointments")
                            .value(
                                org.hamcrest.Matchers
                                    .hasItem(0)))

                .andExpect(
                        jsonPath("$..completedRevenue")
                            .value(
                                org.hamcrest.Matchers
                                    .hasItem(350.0)));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.COMPLETED);
    }

    // ==========================================
    // TEST 14
    // NOTIFICATION RECIPIENTS
    // ==========================================

    @Test
    void shouldSendWorkflowNotificationsToCorrectRecipients()
            throws Exception {

        Long appointmentId =
                createAppointment();

        // Randevu olusturuldu.

        assertEquals(
                1L,
                countNotifications(
                        owner,
                        NotificationType.APPOINTMENT_CREATED,
                        appointmentId));

        assertEquals(
                1L,
                countNotifications(
                        employeeAccount,
                        NotificationType.APPOINTMENT_CREATED,
                        appointmentId));

        assertEquals(
                0L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_CREATED,
                        appointmentId));

        // Randevu onaylandi.

        confirmAppointment(appointmentId);

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_CONFIRMED,
                        appointmentId));

        assertEquals(
                1L,
                countNotifications(
                        employeeAccount,
                        NotificationType.APPOINTMENT_CONFIRMED,
                        appointmentId));

        assertEquals(
                0L,
                countNotifications(
                        owner,
                        NotificationType.APPOINTMENT_CONFIRMED,
                        appointmentId));

        // Calisan randevuyu baslatti.

        startAppointment(appointmentId);

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_STARTED,
                        appointmentId));

        assertEquals(
                0L,
                countNotifications(
                        employeeAccount,
                        NotificationType.APPOINTMENT_STARTED,
                        appointmentId));

        // Calisan randevuyu tamamladi.

        completeAppointment(appointmentId);

        assertEquals(
                1L,
                countNotifications(
                        customer,
                        NotificationType.APPOINTMENT_COMPLETED,
                        appointmentId));

        assertEquals(
                0L,
                countNotifications(
                        employeeAccount,
                        NotificationType.APPOINTMENT_COMPLETED,
                        appointmentId));

        assertAppointmentStatus(
                appointmentId,
                AppointmentStatus.COMPLETED);
    }

    // ==========================================
    // TEST 15
    // APPOINTMENT PRICE SNAPSHOT
    // ==========================================

    @Test
    void shouldPreserveAppointmentSnapshotWhenServiceChanges()
            throws Exception {

        Long appointmentId =
                createConfirmedAppointment();

        String json = """
                {
                    "name": "Premium Sac Kesimi",
                    "description": "Guncellenmis hizmet",
                    "price": 500.00,
                    "durationMinutes": 45
                }
                """;

        mockMvc.perform(

                put("/api/owner/services/"
                        + service.getId())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            ownerToken)

                    .contentType(
                            MediaType.APPLICATION_JSON)

                    .content(json))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.price")
                            .value(500.0))

                .andExpect(
                        jsonPath("$.durationMinutes")
                            .value(45));

        Appointment appointment =
                reloadAppointment(appointmentId);

        // Guncel hizmet bilgileri degismis olmali.

        assertEquals(
                0,
                new BigDecimal("500.00")
                    .compareTo(
                        appointment.getService().getPrice()));

        assertEquals(
                45,
                appointment.getService()
                    .getDurationMinutes());

        assertEquals(
                "Premium Sac Kesimi",
                appointment.getService().getName());

        // Randevunun snapshot bilgileri
        // degismemelidir.

        assertEquals(
                0,
                SERVICE_PRICE.compareTo(
                        appointment.getTotalPrice()));

        assertEquals(
                SERVICE_DURATION,
                appointment.getDurationMinutes());

        assertEquals(
                SERVICE_NAME,
                appointment.getServiceName());

        assertEquals(
                appointmentStart.plusMinutes(
                        SERVICE_DURATION),
                appointment.getEndDateTime());

        employeeAppointment(appointmentId)

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalPrice")
                            .value(350.0))

                .andExpect(
                        jsonPath("$.durationMinutes")
                            .value(30))

                .andExpect(
                        jsonPath("$.serviceName")
                            .value(SERVICE_NAME));

        startAppointment(appointmentId);

        completeAppointment(appointmentId);

        Appointment completed =
                reloadAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.COMPLETED,
                completed.getStatus());

        assertEquals(
                0,
                SERVICE_PRICE.compareTo(
                        completed.getTotalPrice()));
    }
}