package com.berberapp.integration;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.MediaType;
import com.jayway.jsonpath.JsonPath;
import com.berberapp.enums.LeaveRequestStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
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
@Import(EmployeeDashboardApiIntegrationTest.FixedClockConfig.class)
class EmployeeDashboardApiIntegrationTest
        extends BaseIntegrationTest {
    private static final String BASE_URL =
            "/api/employee/dashboard";
    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");
    private static final LocalDateTime NOW =
            LocalDateTime.of(2026, 11, 26, 12, 0);
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock dashboardTestClock() {
            return Clock.fixed(
                    NOW.atZone(ZONE_ID).toInstant(),
                    ZONE_ID
            );
        }
    }
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BarberShopRepository barberShopRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private EmployeeWorkingHoursRepository
            workingHoursRepository;
    @Autowired
    private EmployeeServiceAssignmentRepository
            assignmentRepository;
    @Autowired
    private EmployeeLeaveRepository leaveRepository;
    @Autowired
    private EmployeeLeaveRequestRepository leaveRequestRepository;
    @Autowired
    private BarberServiceRepository barberServiceRepository;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;
    private User owner;
    private User secondOwner;
    private User employeeUser;
    private User otherEmployeeUser;
    private User externalEmployeeUser;
    private User customer;
    private User admin;
    private BarberShop shop;
    private BarberShop secondShop;
    private Employee employee;
    private Employee otherEmployee;
    private Employee externalEmployee;
    private BarberService service;
    private BarberService externalService;
    private String employeeToken;
    // ==========================================
    // TEST SETUP
    // ==========================================
    @BeforeEach
    void setUp() {
        owner = createUser("BARBER_OWNER");
        secondOwner = createUser("BARBER_OWNER");
        employeeUser = createUser("EMPLOYEE");
        otherEmployeeUser = createUser("EMPLOYEE");
        externalEmployeeUser = createUser("EMPLOYEE");
        customer = createUser("CUSTOMER");
        admin = createUser("ADMIN");
        shop = createShop(owner, "Test Barber 1");
        secondShop = createShop(
                secondOwner, "Test Barber 2");
        employee = createEmployee(employeeUser, shop);
        otherEmployee = createEmployee(
                otherEmployeeUser, shop);
        externalEmployee = createEmployee(
                externalEmployeeUser, secondShop);
        service = createService(
                shop, "Sac Kesimi", true);
        externalService = createService(
                secondShop, "Sac Kesimi", true);
        employeeToken =
                jwtService.generateToken(employeeUser);
    }
    // ==========================================
    // HELPER METHODS
    // ==========================================
    private User createUser(String role) {
        User user = new User();
        user.setName(role + " Test");
        user.setEmail(
                UUID.randomUUID() + "@test.com");
        user.setPassword(
                passwordEncoder.encode("Test12345"));
        user.setPhone("05551234567");
        user.setRole(role);
        user.setActive(true);
        user.setPasswordChangeRequired(false);
        return userRepository.saveAndFlush(user);
    }
    private BarberShop createShop(
            User shopOwner,
            String name) {
        BarberShop barberShop = new BarberShop();
        barberShop.setName(name);
        barberShop.setCity("Samsun");
        barberShop.setDistrict("Atakum");
        barberShop.setAddress("Test Adres");
        barberShop.setPhone("05551234567");
        barberShop.setDescription("Test Berber");
        barberShop.setOwner(shopOwner);
        return barberShopRepository
                .saveAndFlush(barberShop);
    }
    private Employee createEmployee(
            User user,
            BarberShop barberShop) {
        Employee newEmployee = new Employee();
        newEmployee.setName(user.getName());
        newEmployee.setPhone(user.getPhone());
        newEmployee.setSpecialization("Sac Kesimi");
        newEmployee.setDescription("Test Calisan");
        newEmployee.setActive(true);
        newEmployee.setBarberShop(barberShop);
        newEmployee.setUser(user);
        return employeeRepository
                .saveAndFlush(newEmployee);
    }
    private BarberService createService(
            BarberShop targetShop,
            String name,
            boolean active) {
        BarberService newService = new BarberService();
        newService.setName(name);
        newService.setDescription("Test Hizmet");
        newService.setPrice(new BigDecimal("350.00"));
        newService.setDurationMinutes(30);
        newService.setActive(active);
        newService.setBarberShop(targetShop);
        return barberServiceRepository
                .saveAndFlush(newService);
    }
    private EmployeeServiceAssignment assignService(
            Employee targetEmployee,
            BarberService targetService) {
        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();
        assignment.setEmployee(targetEmployee);
        assignment.setService(targetService);
        return assignmentRepository
                .saveAndFlush(assignment);
    }
    private EmployeeWorkingHours createWorkingHours(
            Employee targetEmployee,
            boolean workingDay) {
        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();
        hours.setEmployee(targetEmployee);
        hours.setDayOfWeek(NOW.getDayOfWeek());
        hours.setWorkingDay(workingDay);
        if (workingDay) {
            hours.setStartTime(LocalTime.of(9, 0));
            hours.setEndTime(LocalTime.of(18, 0));
        } else {
            hours.setStartTime(null);
            hours.setEndTime(null);
        }
        return workingHoursRepository
                .saveAndFlush(hours);
    }
    private EmployeeLeave createLeave(
            Employee targetEmployee,
            LocalDateTime start,
            LocalDateTime end) {
        EmployeeLeave leave = new EmployeeLeave();
        leave.setEmployee(targetEmployee);
        leave.setLeaveType(LeaveType.ANNUAL_LEAVE);
        leave.setStartDateTime(start);
        leave.setEndDateTime(end);
        leave.setReason("Test izin");
        return leaveRepository.saveAndFlush(leave);
    }
    private Appointment createAppointment(
            Employee targetEmployee,
            LocalDateTime start,
            AppointmentStatus status,
            String price) {
        BarberService selectedService =
                targetEmployee.getBarberShop().getId()
                        .equals(secondShop.getId())
                        ? externalService
                        : service;
        Appointment appointment = new Appointment();
        appointment.setCustomer(customer);
        appointment.setEmployee(targetEmployee);
        appointment.setBarberShop(
                targetEmployee.getBarberShop());
        appointment.setService(selectedService);
        appointment.setServiceName(
                selectedService.getName());
        appointment.setTotalPrice(
                new BigDecimal(price));
        appointment.setDurationMinutes(30);
        appointment.setStartDateTime(start);
        appointment.setEndDateTime(
                start.plusMinutes(30));
        appointment.setStatus(status);
        return appointmentRepository
                .saveAndFlush(appointment);
    }
    private void createDailyStatisticsData() {
        AppointmentStatus[] statuses = {
                AppointmentStatus.PENDING,
                AppointmentStatus.PENDING,
                AppointmentStatus.CONFIRMED,
                AppointmentStatus.CONFIRMED,
                AppointmentStatus.IN_PROGRESS,
                AppointmentStatus.COMPLETED,
                AppointmentStatus.COMPLETED,
                AppointmentStatus.CANCELLED,
                AppointmentStatus.REJECTED,
                AppointmentStatus.NO_SHOW
        };
        LocalDateTime start =
                NOW.toLocalDate().atTime(8, 0);
        for (int i = 0; i < statuses.length; i++) {
            createAppointment(
                    employee,
                    start.plusMinutes(i * 30L),
                    statuses[i],
                    "300.00"
            );
        }
    }
    private String bearer(String token) {
        return "Bearer " + token;
    }
    private ResultActions dashboard(String path)
            throws Exception {
        return dashboard(path, employeeToken);
    }
    private ResultActions dashboard(
            String path,
            String token) throws Exception {
        return mockMvc.perform(
                get(BASE_URL + path)
                        .header(
                                "Authorization",
                                bearer(token)
                        )
        );
    }
    private void createNotification(
            User recipient,
            Long referenceId) {
        notificationService.createNotification(
                recipient.getId(),
                NotificationType.APPOINTMENT_CONFIRMED,
                "Test Bildirim",
                "Randevunuz onaylandi",
                NotificationReferenceType.APPOINTMENT,
                referenceId
        );
    }
    // ==========================================
    // 1. JWT AND ROLE SECURITY - 12 TESTS
    // ==========================================
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "/daily",
            "/weekly",
            "/monthly"
    })
    void shouldAllowAuthenticatedEmployee(String path)
            throws Exception {
        dashboard(path)
                .andExpect(status().isOk());
    }
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "/daily",
            "/weekly",
            "/monthly"
    })
    void shouldRejectMissingToken(String path)
            throws Exception {
        mockMvc.perform(get(BASE_URL + path))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldRejectInvalidToken() throws Exception {
        dashboard("", "invalid-token")
                .andExpect(status().isUnauthorized());
    }
    @ParameterizedTest
    @ValueSource(strings = {
            "CUSTOMER",
            "BARBER_OWNER",
            "ADMIN"
    })
    void shouldRejectUnauthorizedRoles(String role)
            throws Exception {
        User targetUser = switch (role) {
            case "CUSTOMER" -> customer;
            case "BARBER_OWNER" -> owner;
            case "ADMIN" -> admin;
            default -> throw new IllegalArgumentException();
        };
        dashboard(
                "",
                jwtService.generateToken(targetUser)
        ).andExpect(status().isForbidden());
    }
    // ==========================================
    // 2. ACCOUNT SECURITY - 6 TESTS
    // ==========================================
    @Test
    void shouldRejectInactiveUser() throws Exception {
        employeeUser.setActive(false);
        userRepository.saveAndFlush(employeeUser);
        dashboard("")
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldRejectInactiveEmployee()
            throws Exception {
        employee.setActive(false);
        employeeRepository.saveAndFlush(employee);
        dashboard("")
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldRejectRequiredPasswordChange()
            throws Exception {
        employeeUser.setPasswordChangeRequired(true);
        userRepository.saveAndFlush(employeeUser);
        dashboard("")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code")
                        .value("PASSWORD_CHANGE_REQUIRED"));
    }
    @Test
    void shouldRejectOldTokenVersion()
            throws Exception {
        employeeUser.incrementTokenVersion();
        userRepository.saveAndFlush(employeeUser);
        dashboard("")
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldAllowNewTokenVersion()
            throws Exception {
        employeeUser.incrementTokenVersion();
        userRepository.saveAndFlush(employeeUser);
        dashboard(
                "",
                jwtService.generateToken(employeeUser)
        ).andExpect(status().isOk());
    }
    @Test
    void shouldRejectUnlinkedEmployeeAccount()
            throws Exception {
        User unlinkedUser = createUser("EMPLOYEE");
        dashboard(
                "",
                jwtService.generateToken(unlinkedUser)
        ).andExpect(status().isUnauthorized());
    }
    // ==========================================
    // 3. DATA ISOLATION - 6 TESTS
    // ==========================================
    @Test
    void shouldExcludeOtherEmployeeDailyAppointments()
            throws Exception {
        createAppointment(
                employee,
                NOW.plusHours(1),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        createAppointment(
                otherEmployee,
                NOW.plusHours(2),
                AppointmentStatus.CONFIRMED,
                "900.00"
        );
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(1))
                .andExpect(jsonPath("$.expectedRevenue")
                        .value(300.0));
    }
    @Test
    void shouldExcludeExternalShopAppointments()
            throws Exception {
        createAppointment(
                externalEmployee,
                NOW.plusHours(1),
                AppointmentStatus.CONFIRMED,
                "1000.00"
        );
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(0));
    }
    @ParameterizedTest
    @ValueSource(strings = {
            "/weekly",
            "/monthly"
    })
    void shouldIsolatePeriodStatistics(String path)
            throws Exception {
        createAppointment(
                employee,
                NOW,
                AppointmentStatus.COMPLETED,
                "300.00"
        );
        createAppointment(
                otherEmployee,
                NOW.plusHours(1),
                AppointmentStatus.COMPLETED,
                "800.00"
        );
        createAppointment(
                externalEmployee,
                NOW.plusHours(2),
                AppointmentStatus.COMPLETED,
                "1200.00"
        );
        dashboard(path)
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.statistics.totalAppointments")
                        .value(1))
                .andExpect(jsonPath(
                        "$.statistics.completedRevenue")
                        .value(300.0));
    }
    @Test
    void shouldIgnoreExternalEmployeeIdParameter()
            throws Exception {
        mockMvc.perform(
                get(BASE_URL)
                        .param(
                                "employeeId",
                                externalEmployee.getId().toString()
                        )
                        .header(
                                "Authorization",
                                bearer(employeeToken)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.employeeId")
                        .value(employee.getId()));
    }
    @Test
    void shouldReturnProfileOfAuthenticatedEmployee()
            throws Exception {
        dashboard(
                "",
                jwtService.generateToken(otherEmployeeUser)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.employeeId")
                        .value(otherEmployee.getId()))
                .andExpect(jsonPath("$.profile.shopId")
                        .value(shop.getId()));
    }
    // ==========================================
    // 4. DAILY STATISTICS - 6 TESTS
    // ==========================================
    @Test
    void shouldReturnZeroStatisticsWithoutAppointments()
            throws Exception {
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(0))
                .andExpect(jsonPath("$.expectedRevenue")
                        .value(0))
                .andExpect(jsonPath("$.completedRevenue")
                        .value(0));
    }
    @Test
    void shouldCountAllAppointmentStatuses()
            throws Exception {
        createDailyStatisticsData();
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(10))
                .andExpect(jsonPath("$.pendingAppointments")
                        .value(2))
                .andExpect(jsonPath("$.confirmedAppointments")
                        .value(2))
                .andExpect(jsonPath("$.inProgressAppointments")
                        .value(1))
                .andExpect(jsonPath("$.completedAppointments")
                        .value(2))
                .andExpect(jsonPath("$.cancelledAppointments")
                        .value(1))
                .andExpect(jsonPath("$.rejectedAppointments")
                        .value(1))
                .andExpect(jsonPath("$.noShowAppointments")
                        .value(1));
    }
    @Test
    void shouldCalculateExpectedRevenue()
            throws Exception {
        createDailyStatisticsData();
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedRevenue")
                        .value(2100.0));
    }
    @Test
    void shouldCalculateCompletedRevenue()
            throws Exception {
        createDailyStatisticsData();
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedRevenue")
                        .value(600.0));
    }
    @Test
    void shouldUseAppointmentSnapshotPrice()
            throws Exception {
        createAppointment(
                employee,
                NOW,
                AppointmentStatus.COMPLETED,
                "275.50"
        );
        service.setPrice(new BigDecimal("900.00"));
        barberServiceRepository.saveAndFlush(service);
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedRevenue")
                        .value(275.50));
    }
    @Test
    void shouldUseCorrectDailyBoundaries()
            throws Exception {
        LocalDateTime dayStart =
                NOW.toLocalDate().atStartOfDay();
        createAppointment(
                employee,
                dayStart.minusMinutes(30),
                AppointmentStatus.COMPLETED,
                "100.00"
        );
        createAppointment(
                employee,
                dayStart,
                AppointmentStatus.COMPLETED,
                "200.00"
        );
        createAppointment(
                employee,
                dayStart.plusHours(23),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        createAppointment(
                employee,
                dayStart.plusDays(1),
                AppointmentStatus.CONFIRMED,
                "400.00"
        );
        dashboard("/daily")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(2))
                .andExpect(jsonPath("$.expectedRevenue")
                        .value(500.0));
    }
    // ==========================================
    // 5. WEEKLY PERFORMANCE - 4 TESTS
    // ==========================================
    @Test
    void shouldReturnMondayToSundayPeriod()
            throws Exception {
        dashboard("/weekly")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-11-23"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-11-29"))
                .andExpect(jsonPath("$.dailyPerformance",
                        hasSize(7)));
    }
    @Test
    void shouldFillEmptyWeekDaysWithZero()
            throws Exception {
        dashboard("/weekly")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.dailyPerformance[*].totalAppointments",
                        everyItem(is(0))));
    }
    @Test
    void shouldGroupWeeklyAppointmentsByDate()
            throws Exception {
        createAppointment(
                employee,
                NOW.minusDays(2),
                AppointmentStatus.COMPLETED,
                "300.00"
        );
        createAppointment(
                employee,
                NOW.minusDays(2).plusHours(1),
                AppointmentStatus.COMPLETED,
                "400.00"
        );
        createAppointment(
                employee,
                NOW,
                AppointmentStatus.CONFIRMED,
                "500.00"
        );
        dashboard("/weekly")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.statistics.totalAppointments")
                        .value(3))
                .andExpect(jsonPath(
                        "$.dailyPerformance[1].date")
                        .value("2026-11-24"))
                .andExpect(jsonPath(
                        "$.dailyPerformance[1].totalAppointments")
                        .value(2))
                .andExpect(jsonPath(
                        "$.dailyPerformance[1].completedRevenue")
                        .value(700.0))
                .andExpect(jsonPath(
                        "$.dailyPerformance[3].totalAppointments")
                        .value(1));
    }
    @Test
    void shouldExcludeAppointmentsOutsideWeek()
            throws Exception {
        createAppointment(
                employee,
                NOW.minusDays(4),
                AppointmentStatus.COMPLETED,
                "100.00"
        );
        createAppointment(
                employee,
                NOW.minusDays(3),
                AppointmentStatus.COMPLETED,
                "200.00"
        );
        createAppointment(
                employee,
                NOW.plusDays(4),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        dashboard("/weekly")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.statistics.totalAppointments")
                        .value(1))
                .andExpect(jsonPath(
                        "$.statistics.expectedRevenue")
                        .value(200.0));
    }
    // ==========================================
    // 6. MONTHLY PERFORMANCE - 4 TESTS
    // ==========================================
    @Test
    void shouldReturnCurrentCalendarMonth()
            throws Exception {
        dashboard("/monthly")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-11-01"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-11-30"))
                .andExpect(jsonPath("$.dailyPerformance",
                        hasSize(30)));
    }
    @Test
    void shouldFillEmptyMonthDaysWithZero()
            throws Exception {
        dashboard("/monthly")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.dailyPerformance[*].totalAppointments",
                        everyItem(is(0))));
    }
    @Test
    void shouldGroupMonthlyAppointmentsByDate()
            throws Exception {
        createAppointment(
                employee,
                NOW.withDayOfMonth(1),
                AppointmentStatus.COMPLETED,
                "300.00"
        );
        createAppointment(
                employee,
                NOW,
                AppointmentStatus.COMPLETED,
                "500.00"
        );
        dashboard("/monthly")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.statistics.totalAppointments")
                        .value(2))
                .andExpect(jsonPath(
                        "$.statistics.completedRevenue")
                        .value(800.0))
                .andExpect(jsonPath(
                        "$.dailyPerformance[0].totalAppointments")
                        .value(1))
                .andExpect(jsonPath(
                        "$.dailyPerformance[25].totalAppointments")
                        .value(1));
    }
    @Test
    void shouldExcludeAppointmentsOutsideMonth()
            throws Exception {
        LocalDateTime monthStart =
                NOW.toLocalDate()
                        .withDayOfMonth(1)
                        .atStartOfDay();
        createAppointment(
                employee,
                monthStart.minusMinutes(30),
                AppointmentStatus.COMPLETED,
                "100.00"
        );
        createAppointment(
                employee,
                monthStart,
                AppointmentStatus.COMPLETED,
                "200.00"
        );
        createAppointment(
                employee,
                monthStart.plusMonths(1),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        dashboard("/monthly")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.statistics.totalAppointments")
                        .value(1))
                .andExpect(jsonPath(
                        "$.statistics.expectedRevenue")
                        .value(200.0));
    }
    // ==========================================
    // 7. WORK STATUS AND LEAVES - 4 TESTS
    // ==========================================
    @Test
    void shouldReturnWorkingStatus()
            throws Exception {
        createWorkingHours(employee, true);
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workStatus.status")
                        .value("WORKING"))
                .andExpect(jsonPath(
                        "$.workStatus.scheduleConfigured")
                        .value(true))
                .andExpect(jsonPath("$.workStatus.startTime")
                        .value(startsWith("09:00")))
                .andExpect(jsonPath("$.workStatus.endTime")
                        .value(startsWith("18:00")));
    }
    @Test
    void shouldReturnDayOffStatus()
            throws Exception {
        createWorkingHours(employee, false);
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workStatus.status")
                        .value("DAY_OFF"))
                .andExpect(jsonPath("$.workStatus.workingDay")
                        .value(false));
    }
    @Test
    void shouldReturnNotConfiguredStatus()
            throws Exception {
        createWorkingHours(otherEmployee, true);
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workStatus.status")
                        .value("NOT_CONFIGURED"))
                .andExpect(jsonPath(
                        "$.workStatus.scheduleConfigured")
                        .value(false));
    }
    @Test
    void shouldPrioritizeLeaveAndReturnNearestFutureLeave()
            throws Exception {
        createWorkingHours(employee, true);
        EmployeeLeave current = createLeave(
                employee,
                NOW.minusHours(1),
                NOW.plusHours(1)
        );
        createLeave(
                employee,
                NOW.plusDays(5),
                NOW.plusDays(6)
        );
        EmployeeLeave nearest = createLeave(
                employee,
                NOW.plusDays(2),
                NOW.plusDays(3)
        );
        createLeave(
                otherEmployee,
                NOW.plusDays(1),
                NOW.plusDays(2)
        );
        createLeave(
                externalEmployee,
                NOW.minusHours(1),
                NOW.plusHours(1)
        );
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workStatus.status")
                        .value("ON_LEAVE"))
                .andExpect(jsonPath("$.currentLeaves",
                        hasSize(1)))
                .andExpect(jsonPath("$.currentLeaves[0].id")
                        .value(current.getId()))
                .andExpect(jsonPath("$.currentLeaves[0].status")
                        .value("CURRENT"))
                .andExpect(jsonPath("$.nextLeave.id")
                        .value(nearest.getId()))
                .andExpect(jsonPath("$.nextLeave.status")
                        .value("UPCOMING"));
    }
    // ==========================================
    // 8. SERVICE STATISTICS - 2 TESTS
    // ==========================================
    @Test
    void shouldReturnZeroAssignedServices()
            throws Exception {
        assignService(otherEmployee, service);
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.serviceStatistics.totalServices")
                        .value(0))
                .andExpect(jsonPath(
                        "$.serviceStatistics.activeServices")
                        .value(0))
                .andExpect(jsonPath(
                        "$.serviceStatistics.inactiveServices")
                        .value(0));
    }
    @Test
    void shouldCountOnlyOwnActiveAndInactiveServices()
            throws Exception {
        BarberService activeService = createService(
                shop, "Sakal Kesimi", true);
        BarberService inactiveService = createService(
                shop, "Pasif Hizmet", false);
        BarberService otherService = createService(
                shop, "Other Service", true);
        assignService(employee, service);
        assignService(employee, activeService);
        assignService(employee, inactiveService);
        assignService(otherEmployee, otherService);
        assignService(externalEmployee, externalService);
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.serviceStatistics.totalServices")
                        .value(3))
                .andExpect(jsonPath(
                        "$.serviceStatistics.activeServices")
                        .value(2))
                .andExpect(jsonPath(
                        "$.serviceStatistics.inactiveServices")
                        .value(1));
    }
    // ==========================================
    // 9. UPCOMING APPOINTMENTS - 3 TESTS
    // ==========================================
    @Test
    void shouldReturnOnlyFiveUpcomingAppointments()
            throws Exception {
        for (int i = 1; i <= 7; i++) {
            createAppointment(
                    employee,
                    NOW.plusHours(i),
                    AppointmentStatus.CONFIRMED,
                    "300.00"
            );
        }
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upcomingAppointments",
                        hasSize(5)));
    }
    @Test
    void shouldReturnUpcomingAppointmentsInOrder()
            throws Exception {
        Appointment later = createAppointment(
                employee,
                NOW.plusHours(3),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        Appointment earlier = createAppointment(
                employee,
                NOW.plusHours(1),
                AppointmentStatus.PENDING,
                "300.00"
        );
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.upcomingAppointments[0].id")
                        .value(earlier.getId()))
                .andExpect(jsonPath(
                        "$.upcomingAppointments[1].id")
                        .value(later.getId()));
    }
    @Test
    void shouldExcludeInvalidUpcomingAppointments()
            throws Exception {
        createAppointment(
                employee,
                NOW.minusHours(1),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        createAppointment(
                employee,
                NOW,
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        createAppointment(
                employee,
                NOW.plusHours(1),
                AppointmentStatus.CANCELLED,
                "300.00"
        );
        createAppointment(
                employee,
                NOW.plusHours(2),
                AppointmentStatus.COMPLETED,
                "300.00"
        );
        createAppointment(
                otherEmployee,
                NOW.plusHours(3),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        createAppointment(
                externalEmployee,
                NOW.plusHours(4),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        Appointment valid = createAppointment(
                employee,
                NOW.plusHours(5),
                AppointmentStatus.PENDING,
                "300.00"
        );
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upcomingAppointments",
                        hasSize(1)))
                .andExpect(jsonPath(
                        "$.upcomingAppointments[0].id")
                        .value(valid.getId()));
    }
    // ==========================================
    // 10. NOTIFICATIONS - 2 TESTS
    // ==========================================
    @Test
    void shouldReturnZeroUnreadNotifications()
            throws Exception {
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadNotificationCount")
                        .value(0));
    }
    @Test
    void shouldCountOnlyOwnUnreadNotifications()
            throws Exception {
        Appointment first = createAppointment(
                employee,
                NOW.plusHours(1),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        Appointment second = createAppointment(
                employee,
                NOW.plusHours(2),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        Appointment other = createAppointment(
                otherEmployee,
                NOW.plusHours(3),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        createNotification(
                employeeUser, first.getId());
        createNotification(
                employeeUser, second.getId());
        createNotification(
                otherEmployeeUser, other.getId());
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadNotificationCount")
                        .value(2));
    }
    // ==========================================
    // 11. DASHBOARD RESPONSE - 1 TEST
    // ==========================================
    @Test
    void shouldReturnCompleteAndSafeDashboardResponse()
            throws Exception {
        createAppointment(
                employee,
                NOW.plusHours(1),
                AppointmentStatus.CONFIRMED,
                "300.00"
        );
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generatedAt")
                        .value(startsWith("2026-11-26T12:00")))
                .andExpect(jsonPath("$.profile.employeeId")
                        .value(employee.getId()))
                .andExpect(jsonPath("$.profile.shopId")
                        .value(shop.getId()))
                .andExpect(jsonPath("$.profile.shopName")
                        .value(shop.getName()))
                .andExpect(jsonPath("$.dailyStatistics")
                        .exists())
                .andExpect(jsonPath("$.weeklyPerformance")
                        .exists())
                .andExpect(jsonPath("$.monthlyPerformance")
                        .exists())
                .andExpect(jsonPath("$.workStatus")
                        .exists())
                .andExpect(jsonPath("$.serviceStatistics")
                        .exists())
                .andExpect(jsonPath("$.upcomingAppointments",
                        hasSize(1)))
                .andExpect(jsonPath("$.currentLeaves",
                        hasSize(0)))
                .andExpect(jsonPath("$.nextLeave")
                        .doesNotExist())
                .andExpect(jsonPath("$.unreadNotificationCount")
                        .value(0))
                .andExpect(jsonPath("$.profile.password")
                        .doesNotExist())
                .andExpect(jsonPath("$.profile.email")
                        .doesNotExist())
                .andExpect(jsonPath("$.profile.tokenVersion")
                        .doesNotExist())
                .andExpect(jsonPath(
                        "$.upcomingAppointments[0].customerEmail")
                        .doesNotExist())
                .andExpect(jsonPath(
                        "$.upcomingAppointments[0].customerPhone")
                        .doesNotExist());
    }

    // 12. LEAVE REQUEST STATISTICS
    private EmployeeLeaveRequest createLeaveRequest(
            Employee target, LeaveRequestStatus state, int dayOffset) {
        EmployeeLeaveRequest request = new EmployeeLeaveRequest();
        LocalDateTime start = NOW.plusDays(dayOffset);
        request.setEmployee(target);
        request.setLeaveType(LeaveType.ANNUAL_LEAVE);
        request.setStartDateTime(start);
        request.setEndDateTime(start.plusHours(2));
        request.setReason("Test izin talebi");
        request.setStatus(state);
        if (state == LeaveRequestStatus.APPROVED || state == LeaveRequestStatus.REJECTED) {
            request.setReviewedBy(target.getBarberShop().getOwner());
            request.setReviewedAt(NOW);
        }
        if (state == LeaveRequestStatus.APPROVED) {
            request.setApprovedLeave(createLeave(target, start, start.plusHours(2)));
        }
        if (state == LeaveRequestStatus.REJECTED) {
            request.setRejectionReason("Test ret");
        }
        if (state == LeaveRequestStatus.CANCELLED) {
            request.setCancelledAt(NOW);
        }
        return leaveRequestRepository.saveAndFlush(request);
    }

    private void assertLeaveStatistics(int pending, int approved, int rejected,
            int cancelled) throws Exception {
        dashboard("").andExpect(status().isOk())
                .andExpect(jsonPath("$.leaveRequestStatistics.pendingRequests").value(pending))
                .andExpect(jsonPath("$.leaveRequestStatistics.approvedRequests").value(approved))
                .andExpect(jsonPath("$.leaveRequestStatistics.rejectedRequests").value(rejected))
                .andExpect(jsonPath("$.leaveRequestStatistics.cancelledRequests").value(cancelled))
                .andExpect(jsonPath("$.leaveRequestStatistics.totalRequests")
                        .value(pending + approved + rejected + cancelled));
    }

    @Test
    void shouldReturnZeroLeaveRequestStatistics() throws Exception {
        assertLeaveStatistics(0, 0, 0, 0);
    }

    @Test
    void shouldCountAllLeaveRequestStatuses() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.PENDING, 1);
        createLeaveRequest(employee, LeaveRequestStatus.PENDING, 2);
        createLeaveRequest(employee, LeaveRequestStatus.APPROVED, 3);
        createLeaveRequest(employee, LeaveRequestStatus.REJECTED, 4);
        createLeaveRequest(employee, LeaveRequestStatus.CANCELLED, 5);
        assertLeaveStatistics(2, 1, 1, 1);
    }

    @Test
    void shouldExcludeOtherEmployeeLeaveRequests() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.PENDING, 1);
        createLeaveRequest(otherEmployee, LeaveRequestStatus.APPROVED, 2);
        assertLeaveStatistics(1, 0, 0, 0);
    }

    @Test
    void shouldExcludeExternalShopLeaveRequests() throws Exception {
        createLeaveRequest(externalEmployee, LeaveRequestStatus.PENDING, 1);
        assertLeaveStatistics(0, 0, 0, 0);
    }

    @Test
    void shouldNotCountDirectLeavesAsRequests() throws Exception {
        createLeave(employee, NOW.plusDays(1), NOW.plusDays(2));
        assertLeaveStatistics(0, 0, 0, 0);
    }

    @Test
    void shouldCountHistoricalLeaveRequests() throws Exception {
        createLeaveRequest(employee, LeaveRequestStatus.APPROVED, -30);
        assertLeaveStatistics(0, 1, 0, 0);
    }

    @ParameterizedTest
    @EnumSource(value = LeaveRequestStatus.class, names = {"APPROVED", "REJECTED", "CANCELLED"})
    void shouldUpdateStatisticsAfterRequestWorkflow(LeaveRequestStatus targetStatus) throws Exception {
        LocalDateTime start = LocalDateTime.now(ZONE_ID).plusDays(10).withNano(0);
        String body = """
                {"leaveType":"ANNUAL_LEAVE","startDateTime":"%s","endDateTime":"%s","reason":"Test"}
                """.formatted(start, start.plusHours(2));
        String response = mockMvc.perform(post("/api/employee/leave-requests")
                .header("Authorization", bearer(employeeToken))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        assertLeaveStatistics(1, 0, 0, 0);
        String ownerToken = bearer(jwtService.generateToken(owner));
        String ownerPath = "/api/owner/leave-requests/" + id.longValue();
        switch (targetStatus) {
            case APPROVED -> mockMvc.perform(patch(ownerPath + "/approve")
                    .header("Authorization", ownerToken)).andExpect(status().isOk());
            case REJECTED -> mockMvc.perform(patch(ownerPath + "/reject")
                    .header("Authorization", ownerToken).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"rejectionReason\":\"Test ret\"}")).andExpect(status().isOk());
            case CANCELLED -> mockMvc.perform(patch("/api/employee/leave-requests/" + id.longValue() + "/cancel")
                    .header("Authorization", bearer(employeeToken))).andExpect(status().isOk());
            default -> throw new IllegalArgumentException();
        }
        assertLeaveStatistics(0, targetStatus == LeaveRequestStatus.APPROVED ? 1 : 0,
                targetStatus == LeaveRequestStatus.REJECTED ? 1 : 0,
                targetStatus == LeaveRequestStatus.CANCELLED ? 1 : 0);
    }
}
