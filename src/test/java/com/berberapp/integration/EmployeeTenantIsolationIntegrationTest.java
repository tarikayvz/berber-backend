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
import org.springframework.test.web.servlet.ResultActions;

import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.berberapp.entity.*;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.*;
import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class EmployeeTenantIsolationIntegrationTest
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

    private static final String PASSWORD =
            "TestPassword123!";

    private static final String OWNER_URL =
            "/api/owner/employees";

    private static final String EMPLOYEE_URL =
            "/api/employee";

    private static final String PROFILE_UPDATE_JSON = """
            {
                "name": "Unauthorized Name",
                "phone": "05559999999",
                "specialization": "Unauthorized",
                "description": "Unauthorized update"
            }
            """;

    private static final String RESET_PASSWORD_JSON = """
            {
                "temporaryPassword": "Unauthorized123!"
            }
            """;

    // ==========================================
    // TENANT FIXTURE
    // ==========================================

    private record Tenant(
            User owner,
            User account,
            User customer,
            BarberShop shop,
            Employee employee,
            BarberService service,
            EmployeeWorkingHours workingHours,
            EmployeeLeave leave,
            Appointment appointment,
            String ownerToken,
            String employeeToken) {
    }

    private Tenant tenantA;

    private Tenant tenantB;

    private LocalDateTime appointmentStart;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        appointmentStart = LocalDate
                .now(ZONE_ID)
                .plusDays(3)
                .atTime(10, 0);

        tenantA = createTenant(
                "A",
                new BigDecimal("350.00"));

        tenantB = createTenant(
                "B",
                new BigDecimal("900.00"));

        refreshDatabaseState();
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
                passwordEncoder.encode(PASSWORD));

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

    private BarberShop createShop(
            String suffix,
            User owner) {

        BarberShop shop = new BarberShop();

        shop.setName("Tenant Barber " + suffix);

        shop.setCity("Samsun");

        shop.setDistrict("Atakum");

        shop.setAddress("Test Address " + suffix);

        shop.setPhone("05550001122");

        shop.setDescription("Tenant isolation test");

        shop.setOwner(owner);

        return barberShopRepository
                .saveAndFlush(shop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(
            String suffix,
            BarberShop shop,
            User account) {

        Employee employee = new Employee();

        employee.setName(account.getName());

        employee.setPhone(account.getPhone());

        employee.setSpecialization(
                "Specialization " + suffix);

        employee.setDescription(
                "Employee " + suffix);

        employee.setActive(true);

        employee.setBarberShop(shop);

        employee.setUser(account);

        return employeeRepository
                .saveAndFlush(employee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================

    private BarberService createService(
            String suffix,
            BarberShop shop,
            BigDecimal price) {

        BarberService service =
                new BarberService();

        service.setName("Service " + suffix);

        service.setDescription(
                "Service description " + suffix);

        service.setPrice(price);

        service.setDurationMinutes(30);

        service.setActive(true);

        service.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(service);
    }

    // ==========================================
    // HELPER: CREATE ASSIGNMENT
    // ==========================================

    private void assignService(
            Employee employee,
            BarberService service) {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(employee);

        assignment.setService(service);

        assignmentRepository
                .saveAndFlush(assignment);
    }

    // ==========================================
    // HELPER: CREATE WORKING HOURS
    // ==========================================

    private EmployeeWorkingHours createWorkingHours(
            Employee employee) {

        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

        hours.setEmployee(employee);

        hours.setDayOfWeek(
                appointmentStart.getDayOfWeek());

        hours.setStartTime(
                LocalTime.of(9, 0));

        hours.setEndTime(
                LocalTime.of(18, 0));

        hours.setWorkingDay(true);

        return workingHoursRepository
                .saveAndFlush(hours);
    }

    // ==========================================
    // HELPER: CREATE LEAVE
    // ==========================================

    private EmployeeLeave createLeave(
            String suffix,
            Employee employee) {

        EmployeeLeave leave =
                new EmployeeLeave();

        leave.setEmployee(employee);

        leave.setLeaveType(
                LeaveType.HOURLY_LEAVE);

        leave.setStartDateTime(
                appointmentStart.plusHours(3));

        leave.setEndDateTime(
                appointmentStart.plusHours(4));

        leave.setReason(
                "Private leave " + suffix);

        return leaveRepository
                .saveAndFlush(leave);
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT
    // ==========================================

    private Appointment createAppointment(
            String suffix,
            User customer,
            BarberShop shop,
            Employee employee,
            BarberService service,
            LocalDateTime start,
            AppointmentStatus status) {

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

        appointment.setStatus(status);

        appointment.setCustomerNote(
                "Private appointment " + suffix);

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    // ==========================================
    // HELPER: CREATE COMPLETE TENANT
    // ==========================================

    private Tenant createTenant(
            String suffix,
            BigDecimal price) {

        User owner = createUser(
                "Owner " + suffix,
                "BARBER_OWNER");

        User account = createUser(
                "Employee " + suffix,
                "EMPLOYEE");

        User customer = createUser(
                "Customer " + suffix,
                "CUSTOMER");

        BarberShop shop =
                createShop(suffix, owner);

        Employee employee =
                createEmployee(
                        suffix,
                        shop,
                        account);

        BarberService service =
                createService(
                        suffix,
                        shop,
                        price);

        assignService(employee, service);

        EmployeeWorkingHours hours =
                createWorkingHours(employee);

        EmployeeLeave leave =
                createLeave(suffix, employee);

        Appointment appointment =
                createAppointment(
                        suffix,
                        customer,
                        shop,
                        employee,
                        service,
                        appointmentStart,
                        AppointmentStatus.CONFIRMED);

        return new Tenant(
                owner,
                account,
                customer,
                shop,
                employee,
                service,
                hours,
                leave,
                appointment,
                createToken(owner),
                createToken(account));
    }

    // ==========================================
    // HELPER: REFRESH DATABASE
    // ==========================================

    private void refreshDatabaseState() {

        entityManager.flush();

        entityManager.clear();
    }

    // ==========================================
    // HELPER: OWNER EMPLOYEE PATH
    // ==========================================

    private String ownerEmployeePath(
            Tenant tenant) {

        return OWNER_URL
                + "/"
                + tenant.employee().getId();
    }

    // ==========================================
    // HELPER: ASSERT NOT FOUND
    // ==========================================

    private void assertNotFound(
            ResultActions result,
            String expectedCode)
            throws Exception {

        result
            .andExpect(status().isNotFound())

            .andExpect(
                    jsonPath("$.code")
                        .value(expectedCode));
    }

    // ==========================================
    // HELPER: WORKING HOURS JSON
    // ==========================================

    private String workingHoursJson() {

        return """
                {
                    "dayOfWeek": "%s",
                    "startTime": "12:00:00",
                    "endTime": "20:00:00",
                    "workingDay": true
                }
                """.formatted(
                        appointmentStart.getDayOfWeek());
    }

    // ==========================================
    // HELPER: LEAVE JSON
    // ==========================================

    private String leaveJson() {

        return """
                {
                    "leaveType": "HOURLY_LEAVE",
                    "startDateTime": "%s",
                    "endDateTime": "%s",
                    "reason": "Unauthorized leave"
                }
                """.formatted(
                        appointmentStart.plusDays(1),
                        appointmentStart
                            .plusDays(1)
                            .plusHours(1));
    }

    // ==========================================
    // HELPER: UNREAD NOTIFICATIONS
    // ==========================================

    private long unreadCount(Tenant tenant) {

        return notificationService

                .getUnreadCount(
                        tenant.account().getEmail())

                .getUnreadCount();
    }

    // ==========================================
    // HELPER: RELOAD EMPLOYEE
    // ==========================================

    private Employee reloadEmployee(
            Tenant tenant) {

        refreshDatabaseState();

        return employeeRepository

                .findById(
                        tenant.employee().getId())

                .orElseThrow();
    }

    // ==========================================
    // HELPER: RELOAD ACCOUNT
    // ==========================================

    private User reloadAccount(
            Tenant tenant) {

        refreshDatabaseState();

        return userRepository

                .findById(
                        tenant.account().getId())

                .orElseThrow();
    }

    // ==========================================
    // HELPER: RELOAD APPOINTMENT
    // ==========================================

    private Appointment reloadAppointment(
            Tenant tenant) {

        refreshDatabaseState();

        return appointmentRepository

                .findById(
                        tenant.appointment().getId())

                .orElseThrow();
    }

    // ==========================================
    // TEST 01
    // OWNER CANNOT UPDATE FOREIGN EMPLOYEE
    // ==========================================

    @Test
    void shouldRejectUpdatingAnotherTenantEmployee()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    put(ownerEmployeePath(tenantB))

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(PROFILE_UPDATE_JSON)),

                "EMPLOYEE_NOT_FOUND");

        Employee employee =
                reloadEmployee(tenantB);

        User account =
                reloadAccount(tenantB);

        assertEquals(
                "Employee B",
                employee.getName());

        assertEquals(
                "Employee B",
                account.getName());

        assertEquals(
                "05551234567",
                employee.getPhone());

        assertEquals(
                "Specialization B",
                employee.getSpecialization());

        assertEquals(
                0L,
                unreadCount(tenantB));
    }

    // ==========================================
    // TEST 02
    // OWNER CANNOT DEACTIVATE FOREIGN EMPLOYEE
    // ==========================================

    @Test
    void shouldRejectDeactivatingAnotherTenantEmployee()
            throws Exception {

        long originalVersion =
                tenantB.account().getTokenVersion();

        assertNotFound(

                mockMvc.perform(

                    patch(ownerEmployeePath(tenantB)
                            + "/deactivate")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())),

                "EMPLOYEE_NOT_FOUND");

        assertTrue(
                reloadEmployee(tenantB).isActive());

        User account =
                reloadAccount(tenantB);

        assertTrue(account.isActive());

        assertEquals(
                originalVersion,
                account.getTokenVersion());

        mockMvc.perform(

                get(EMPLOYEE_URL + "/profile")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantB.employeeToken()))

                .andExpect(status().isOk());
    }

    // ==========================================
    // TEST 03
    // OWNER CANNOT VIEW FOREIGN EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldRejectReadingAnotherTenantEmployeeAccount()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    get(ownerEmployeePath(tenantB)
                            + "/account")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())),

                "EMPLOYEE_NOT_FOUND");

        // Gercek hesap sahibi erisebilmelidir.

        mockMvc.perform(

                get(ownerEmployeePath(tenantB)
                        + "/account")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantB.ownerToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.employeeId")
                            .value(
                                tenantB.employee().getId()))

                .andExpect(
                        jsonPath("$.accountExists")
                            .value(true))

                .andExpect(
                        jsonPath("$.email")
                            .value(
                                tenantB.account().getEmail()));
    }

    // ==========================================
    // TEST 04
    // OWNER CANNOT RESET FOREIGN ACCOUNT PASSWORD
    // ==========================================

    @Test
    void shouldRejectResettingAnotherTenantEmployeePassword()
            throws Exception {

        String originalPassword =
                tenantB.account().getPassword();

        long originalVersion =
                tenantB.account().getTokenVersion();

        assertNotFound(

                mockMvc.perform(

                    patch(ownerEmployeePath(tenantB)
                            + "/account/reset-password")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(RESET_PASSWORD_JSON)),

                "EMPLOYEE_NOT_FOUND");

        User account =
                reloadAccount(tenantB);

        assertEquals(
                originalPassword,
                account.getPassword());

        assertEquals(
                originalVersion,
                account.getTokenVersion());

        assertFalse(
                account.isPasswordChangeRequired());

        assertTrue(
                passwordEncoder.matches(
                        PASSWORD,
                        account.getPassword()));

        mockMvc.perform(

                get(EMPLOYEE_URL + "/profile")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantB.employeeToken()))

                .andExpect(status().isOk());
    }

    // ==========================================
    // TEST 05
    // OWNER CANNOT CHANGE FOREIGN WORKING HOURS
    // ==========================================

    @Test
    void shouldRejectChangingAnotherTenantWorkingHours()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    put(ownerEmployeePath(tenantB)
                            + "/working-hours")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(workingHoursJson())),

                "EMPLOYEE_NOT_FOUND");

        refreshDatabaseState();

        EmployeeWorkingHours hours =
                workingHoursRepository

                    .findByEmployeeIdAndDayOfWeek(
                            tenantB.employee().getId(),
                            appointmentStart.getDayOfWeek())

                    .orElseThrow();

        assertEquals(
                LocalTime.of(9, 0),
                hours.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                hours.getEndTime());

        assertTrue(hours.isWorkingDay());

        assertEquals(
                0L,
                unreadCount(tenantB));
    }

    // ==========================================
    // TEST 06
    // OWNER CANNOT CREATE FOREIGN EMPLOYEE LEAVE
    // ==========================================

    @Test
    void shouldRejectCreatingLeaveForAnotherTenantEmployee()
            throws Exception {

        long before = leaveRepository

                .findByEmployeeId(
                        tenantB.employee().getId())

                .size();

        assertNotFound(

                mockMvc.perform(

                    post(ownerEmployeePath(tenantB)
                            + "/leaves")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(leaveJson())),

                "EMPLOYEE_NOT_FOUND");

        refreshDatabaseState();

        assertEquals(
                before,
                leaveRepository

                    .findByEmployeeId(
                            tenantB.employee().getId())

                    .size());

        assertEquals(
                0L,
                unreadCount(tenantB));
    }

    // ==========================================
    // TEST 07
    // OWNER CANNOT DELETE FOREIGN LEAVE
    // ==========================================

    @Test
    void shouldRejectDeletingAnotherTenantLeave()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    delete(ownerEmployeePath(tenantB)
                            + "/leaves/"
                            + tenantB.leave().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())),

                "EMPLOYEE_NOT_FOUND");

        refreshDatabaseState();

        assertTrue(
                leaveRepository.existsById(
                        tenantB.leave().getId()));

        // Kendi calisan ID'si ile yabanci izin
        // ID'si gondermek de engellenmelidir.

        mockMvc.perform(

                delete(ownerEmployeePath(tenantA)
                        + "/leaves/"
                        + tenantB.leave().getId())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.ownerToken()))

                .andExpect(status().isNotFound());

        refreshDatabaseState();

        assertTrue(
                leaveRepository.existsById(
                        tenantB.leave().getId()));

        assertEquals(
                0L,
                unreadCount(tenantA));

        assertEquals(
                0L,
                unreadCount(tenantB));
    }

    // ==========================================
    // TEST 08
    // OWNER CANNOT ASSIGN FOREIGN SERVICES
    // ==========================================

    @Test
    void shouldRejectAssigningServiceToAnotherTenantEmployee()
            throws Exception {

        String json = """
                {
                    "serviceId": %d
                }
                """.formatted(
                        tenantA.service().getId());

        assertNotFound(

                mockMvc.perform(

                    post(ownerEmployeePath(tenantB)
                            + "/services")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(json)),

                "EMPLOYEE_NOT_FOUND");

        refreshDatabaseState();

        assertFalse(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            tenantB.employee().getId(),
                            tenantA.service().getId()));

        assertTrue(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            tenantB.employee().getId(),
                            tenantB.service().getId()));

        assertEquals(
                0L,
                unreadCount(tenantB));
    }

    // ==========================================
    // TEST 09
    // OWNER CANNOT REMOVE FOREIGN ASSIGNMENT
    // ==========================================

    @Test
    void shouldRejectRemovingAnotherTenantServiceAssignment()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    delete(ownerEmployeePath(tenantB)
                            + "/services/"
                            + tenantB.service().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())),

                "EMPLOYEE_NOT_FOUND");

        refreshDatabaseState();

        assertTrue(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            tenantB.employee().getId(),
                            tenantB.service().getId()));

        assertEquals(
                0L,
                unreadCount(tenantB));
    }

    // ==========================================
    // TEST 10
    // EMPLOYEE CANNOT READ FOREIGN APPOINTMENT
    // ==========================================

    @Test
    void shouldRejectReadingAnotherTenantAppointment()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    get(EMPLOYEE_URL
                            + "/appointments/"
                            + tenantB.appointment().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.employeeToken())),

                "APPOINTMENT_NOT_FOUND");

        // Calisan kendi randevusuna erisebilir.

        mockMvc.perform(

                get(EMPLOYEE_URL
                        + "/appointments/"
                        + tenantA.appointment().getId())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.employeeId")
                            .value(
                                tenantA.employee().getId()))

                .andExpect(
                        jsonPath("$.customerName")
                            .value("Customer A"));

        // Liste endpoint'i de izole olmalidir.

        mockMvc.perform(

                get(EMPLOYEE_URL + "/appointments")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken())

                    .param(
                            "startDate",
                            appointmentStart
                                .toLocalDate()
                                .toString())

                    .param(
                            "endDate",
                            appointmentStart
                                .toLocalDate()
                                .toString()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.length()")
                            .value(1))

                .andExpect(
                        jsonPath("$[0].id")
                            .value(
                                tenantA.appointment().getId()));
    }

    // ==========================================
    // TEST 11
    // EMPLOYEE CANNOT START FOREIGN APPOINTMENT
    // ==========================================

    @Test
    void shouldRejectStartingAnotherTenantAppointment()
            throws Exception {

        // Randevuyu baslatilabilir zaman araligina
        // getiriyoruz. Boylece zaman kontrolu
        // yetkilendirme testini maskelemez.

        Appointment appointment =
                reloadAppointment(tenantB);

        LocalDateTime start =
                LocalDateTime.now(ZONE_ID)
                    .minusMinutes(5);

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(
                start.plusMinutes(30));

        appointmentRepository
                .saveAndFlush(appointment);

        refreshDatabaseState();

        assertNotFound(

                mockMvc.perform(

                    patch(EMPLOYEE_URL
                            + "/appointments/"
                            + tenantB.appointment().getId()
                            + "/start")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.employeeToken())),

                "APPOINTMENT_NOT_FOUND");

        assertEquals(
                AppointmentStatus.CONFIRMED,
                reloadAppointment(tenantB).getStatus());

        assertEquals(
                0L,
                unreadCount(tenantA));

        assertEquals(
                0L,
                unreadCount(tenantB));

        assertEquals(
                0L,
                notificationService

                    .getUnreadCount(
                            tenantB.customer().getEmail())

                    .getUnreadCount());

        // Yetkili calisan ayni randevuyu baslatabilir.

        mockMvc.perform(

                patch(EMPLOYEE_URL
                        + "/appointments/"
                        + tenantB.appointment().getId()
                        + "/start")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantB.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.status")
                            .value("IN_PROGRESS"));

        assertEquals(
                AppointmentStatus.IN_PROGRESS,
                reloadAppointment(tenantB).getStatus());
    }

    // ==========================================
    // TEST 12
    // EMPLOYEE CANNOT READ FOREIGN LEAVE
    // ==========================================

    @Test
    void shouldRejectReadingAnotherTenantLeave()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    get(EMPLOYEE_URL
                            + "/leaves/"
                            + tenantB.leave().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.employeeToken())),

                "LEAVE_NOT_FOUND");

        mockMvc.perform(

                get(EMPLOYEE_URL
                        + "/leaves/"
                        + tenantA.leave().getId())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id")
                            .value(
                                tenantA.leave().getId()))

                .andExpect(
                        jsonPath("$.reason")
                            .value("Private leave A"));

        mockMvc.perform(

                get(EMPLOYEE_URL + "/leaves")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.length()")
                            .value(1))

                .andExpect(
                        jsonPath("$[0].id")
                            .value(
                                tenantA.leave().getId()));
    }

    // ==========================================
    // TEST 13
    // EMPLOYEE CANNOT READ FOREIGN SERVICE
    // ==========================================

    @Test
    void shouldRejectReadingAnotherTenantService()
            throws Exception {

        assertNotFound(

                mockMvc.perform(

                    get(EMPLOYEE_URL
                            + "/services/"
                            + tenantB.service().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.employeeToken())),

                "SERVICE_NOT_FOUND");

        mockMvc.perform(

                get(EMPLOYEE_URL
                        + "/services/"
                        + tenantA.service().getId())

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.serviceId")
                            .value(
                                tenantA.service().getId()))

                .andExpect(
                        jsonPath("$.serviceName")
                            .value("Service A"));

        mockMvc.perform(

                get(EMPLOYEE_URL + "/services")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.length()")
                            .value(1))

                .andExpect(
                        jsonPath("$[0].serviceId")
                            .value(
                                tenantA.service().getId()));
    }

    // ==========================================
    // TEST 14
    // DASHBOARD TENANT ISOLATION
    // ==========================================

    @Test
    void shouldIsolateEmployeeDashboardData()
            throws Exception {

        LocalDateTime today =
                LocalDate.now(ZONE_ID)
                    .atStartOfDay();

        // A calisaninin bugun 1 tamamlanan randevusu.
        // Toplam gelir: 350 TL.

        createAppointment(
                "A completed",
                tenantA.customer(),
                tenantA.shop(),
                tenantA.employee(),
                tenantA.service(),
                today,
                AppointmentStatus.COMPLETED);

        // B calisaninin bugun 2 tamamlanan randevusu.
        // Toplam gelir: 1800 TL.

        createAppointment(
                "B completed 1",
                tenantB.customer(),
                tenantB.shop(),
                tenantB.employee(),
                tenantB.service(),
                today,
                AppointmentStatus.COMPLETED);

        createAppointment(
                "B completed 2",
                tenantB.customer(),
                tenantB.shop(),
                tenantB.employee(),
                tenantB.service(),
                today.plusMinutes(30),
                AppointmentStatus.COMPLETED);

        // A calisanina 1 bildirim.

        notificationService.createNotification(
                tenantA.account().getId(),
                NotificationType.SYSTEM_ANNOUNCEMENT,
                "Tenant A notification",
                "Private notification A",
                null,
                null);

        // B calisanina 2 bildirim.

        notificationService.createNotification(
                tenantB.account().getId(),
                NotificationType.SYSTEM_ANNOUNCEMENT,
                "Tenant B notification 1",
                "Private notification B1",
                null,
                null);

        notificationService.createNotification(
                tenantB.account().getId(),
                NotificationType.SYSTEM_ANNOUNCEMENT,
                "Tenant B notification 2",
                "Private notification B2",
                null,
                null);

        refreshDatabaseState();

        // ======================================
        // TENANT A DASHBOARD
        // ======================================

        mockMvc.perform(

                get(EMPLOYEE_URL + "/dashboard")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantA.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.profile.employeeId")
                            .value(
                                tenantA.employee().getId()))

                .andExpect(
                        jsonPath("$.profile.employeeName")
                            .value("Employee A"))

                .andExpect(
                        jsonPath("$.profile.shopId")
                            .value(
                                tenantA.shop().getId()))

                .andExpect(
                        jsonPath(
                            "$.dailyStatistics.totalAppointments")
                            .value(1))

                .andExpect(
                        jsonPath(
                            "$.dailyStatistics.completedAppointments")
                            .value(1))

                .andExpect(
                        jsonPath(
                            "$.dailyStatistics.completedRevenue")
                            .value(350.0))

                .andExpect(
                        jsonPath(
                            "$.upcomingAppointments.length()")
                            .value(1))

                .andExpect(
                        jsonPath(
                            "$.upcomingAppointments[0].id")
                            .value(
                                tenantA.appointment().getId()))

                .andExpect(
                        jsonPath("$.nextLeave.id")
                            .value(
                                tenantA.leave().getId()))

                .andExpect(
                        jsonPath("$.currentLeaves.length()")
                            .value(0))

                .andExpect(
                        jsonPath("$.unreadNotificationCount")
                            .value(1));

        // ======================================
        // TENANT B DASHBOARD
        // ======================================

        mockMvc.perform(

                get(EMPLOYEE_URL + "/dashboard")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantB.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.profile.employeeId")
                            .value(
                                tenantB.employee().getId()))

                .andExpect(
                        jsonPath("$.profile.employeeName")
                            .value("Employee B"))

                .andExpect(
                        jsonPath("$.profile.shopId")
                            .value(
                                tenantB.shop().getId()))

                .andExpect(
                        jsonPath(
                            "$.dailyStatistics.totalAppointments")
                            .value(2))

                .andExpect(
                        jsonPath(
                            "$.dailyStatistics.completedAppointments")
                            .value(2))

                .andExpect(
                        jsonPath(
                            "$.dailyStatistics.completedRevenue")
                            .value(1800.0))

                .andExpect(
                        jsonPath(
                            "$.upcomingAppointments.length()")
                            .value(1))

                .andExpect(
                        jsonPath(
                            "$.upcomingAppointments[0].id")
                            .value(
                                tenantB.appointment().getId()))

                .andExpect(
                        jsonPath("$.nextLeave.id")
                            .value(
                                tenantB.leave().getId()))

                .andExpect(
                        jsonPath("$.unreadNotificationCount")
                            .value(2));
    }

    // ==========================================
    // TEST 15
    // UNAUTHORIZED OPERATIONS PRESERVE DATA
    // ==========================================

    @Test
    void shouldPreserveDataAfterUnauthorizedOperations()
            throws Exception {

        long employeeCountBefore =
                employeeRepository.count();

        long userCountBefore =
                userRepository.count();

        long leaveCountBefore =
                leaveRepository.count();

        long assignmentCountBefore =
                assignmentRepository.count();

        long appointmentCountBefore =
                appointmentRepository.count();

        long notificationCountABefore =
                unreadCount(tenantA);

        long notificationCountBBefore =
                unreadCount(tenantB);

        String passwordBefore =
                tenantB.account().getPassword();

        long versionBefore =
                tenantB.account().getTokenVersion();

        // ======================================
        // 1. UNAUTHORIZED PROFILE UPDATE
        // ======================================

        assertNotFound(

                mockMvc.perform(

                    put(ownerEmployeePath(tenantB))

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(PROFILE_UPDATE_JSON)),

                "EMPLOYEE_NOT_FOUND");

        // ======================================
        // 2. UNAUTHORIZED PASSWORD RESET
        // ======================================

        assertNotFound(

                mockMvc.perform(

                    patch(ownerEmployeePath(tenantB)
                            + "/account/reset-password")

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())

                        .contentType(
                                MediaType.APPLICATION_JSON)

                        .content(RESET_PASSWORD_JSON)),

                "EMPLOYEE_NOT_FOUND");

        // ======================================
        // 3. UNAUTHORIZED LEAVE DELETION
        // ======================================

        assertNotFound(

                mockMvc.perform(

                    delete(ownerEmployeePath(tenantB)
                            + "/leaves/"
                            + tenantB.leave().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())),

                "EMPLOYEE_NOT_FOUND");

        // ======================================
        // 4. UNAUTHORIZED ASSIGNMENT REMOVAL
        // ======================================

        assertNotFound(

                mockMvc.perform(

                    delete(ownerEmployeePath(tenantB)
                            + "/services/"
                            + tenantB.service().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.ownerToken())),

                "EMPLOYEE_NOT_FOUND");

        // ======================================
        // 5. UNAUTHORIZED APPOINTMENT ACCESS
        // ======================================

        assertNotFound(

                mockMvc.perform(

                    get(EMPLOYEE_URL
                            + "/appointments/"
                            + tenantB.appointment().getId())

                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tenantA.employeeToken())),

                "APPOINTMENT_NOT_FOUND");

        // ======================================
        // DATABASE ASSERTIONS
        // ======================================

        refreshDatabaseState();

        assertEquals(
                employeeCountBefore,
                employeeRepository.count());

        assertEquals(
                userCountBefore,
                userRepository.count());

        assertEquals(
                leaveCountBefore,
                leaveRepository.count());

        assertEquals(
                assignmentCountBefore,
                assignmentRepository.count());

        assertEquals(
                appointmentCountBefore,
                appointmentRepository.count());

        Employee employee =
                reloadEmployee(tenantB);

        assertEquals(
                "Employee B",
                employee.getName());

        assertTrue(employee.isActive());

        User account =
                reloadAccount(tenantB);

        assertEquals(
                passwordBefore,
                account.getPassword());

        assertEquals(
                versionBefore,
                account.getTokenVersion());

        assertFalse(
                account.isPasswordChangeRequired());

        assertTrue(account.isActive());

        assertTrue(
                leaveRepository.existsById(
                        tenantB.leave().getId()));

        assertTrue(

                assignmentRepository

                    .existsByEmployeeIdAndServiceId(
                            tenantB.employee().getId(),
                            tenantB.service().getId()));

        assertEquals(
                AppointmentStatus.CONFIRMED,
                reloadAppointment(tenantB).getStatus());

        assertEquals(
                notificationCountABefore,
                unreadCount(tenantA));

        assertEquals(
                notificationCountBBefore,
                unreadCount(tenantB));

        // Yetkisiz islemler gercek calisanin
        // oturumunu etkilememelidir.

        mockMvc.perform(

                get(EMPLOYEE_URL + "/profile")

                    .header(
                            HttpHeaders.AUTHORIZATION,
                            tenantB.employeeToken()))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.name")
                            .value("Employee B"));
    }
}