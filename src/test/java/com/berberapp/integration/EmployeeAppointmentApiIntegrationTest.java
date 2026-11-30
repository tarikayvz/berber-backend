package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.JwtService;

import jakarta.persistence.EntityManager;

@AutoConfigureMockMvc
@Transactional
class EmployeeAppointmentApiIntegrationTest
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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String BASE_PATH =
        "/api/employee/appointments";

    private static final String PASSWORD =
        "GucluSifre123!";

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User customer;

    private User employeeAccount;

    private User secondEmployeeAccount;

    private Employee employee;

    private Employee secondEmployee;

    private BarberShop shop;

    private BarberService barberService;

    private String employeeToken;

    private String secondEmployeeToken;

    private LocalDate today;

    private LocalDate futureDate;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        today = LocalDate.now(ZONE_ID);

        futureDate = today.plusDays(3);

        owner = createUser(
            "BARBER_OWNER",
            "Isletme Sahibi");

        customer = createUser(
            "CUSTOMER",
            "Ahmet Demir");

        shop = createShop(owner);

        employeeAccount = createUser(
            "EMPLOYEE",
            "Mehmet Yilmaz");

        secondEmployeeAccount = createUser(
            "EMPLOYEE",
            "Ali Kaya");

        employee = createEmployee(
            shop,
            employeeAccount);

        secondEmployee = createEmployee(
            shop,
            secondEmployeeAccount);

        barberService = createService(shop);

        employeeToken =
            jwtService.generateToken(
                employeeAccount);

        secondEmployeeToken =
            jwtService.generateToken(
                secondEmployeeAccount);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String uniqueEmail() {

        return UUID.randomUUID()
            + "@example.com";
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private User createUser(
            String role,
            String name) {

        User user = new User();

        user.setName(name);
        user.setEmail(uniqueEmail());

        user.setPassword(
            passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");
        user.setRole(role);
        user.setActive(true);
        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    private BarberShop createShop(User owner) {

        BarberShop shop = new BarberShop();

        shop.setName("Elite Premium Barber");
        shop.setCity("Samsun");
        shop.setDistrict("Atakum");
        shop.setAddress("Test Mahallesi No 10");
        shop.setPhone("05550001122");
        shop.setDescription("Test isletmesi");
        shop.setOwner(owner);

        return barberShopRepository
            .saveAndFlush(shop);
    }

    private Employee createEmployee(
            BarberShop shop,
            User account) {

        Employee employee = new Employee();

        employee.setName(account.getName());
        employee.setPhone(account.getPhone());
        employee.setSpecialization("Sac Kesimi");
        employee.setDescription("Test calisani");
        employee.setActive(true);
        employee.setBarberShop(shop);
        employee.setUser(account);

        return employeeRepository
            .saveAndFlush(employee);
    }

    private BarberService createService(
            BarberShop shop) {

        BarberService service =
            new BarberService();

        service.setName("Sac Kesimi");
        service.setDescription("Standart kesim");

        service.setPrice(
            new BigDecimal("300.00"));

        service.setDurationMinutes(30);
        service.setActive(true);
        service.setBarberShop(shop);

        return barberServiceRepository
            .saveAndFlush(service);
    }

    private Appointment createAppointment(

            Employee targetEmployee,

            BarberService targetService,

            LocalDateTime startDateTime,

            AppointmentStatus status) {

        Appointment appointment =
            new Appointment();

        appointment.setCustomer(customer);

        appointment.setEmployee(
            targetEmployee);

        appointment.setBarberShop(
            targetEmployee.getBarberShop());

        appointment.setService(targetService);

        appointment.setServiceName(
            targetService.getName());

        appointment.setTotalPrice(
            targetService.getPrice());

        appointment.setDurationMinutes(
            targetService.getDurationMinutes());

        appointment.setStartDateTime(
            startDateTime);

        appointment.setEndDateTime(
            startDateTime.plusMinutes(
                targetService.getDurationMinutes()));

        appointment.setStatus(status);

        appointment.setCustomerNote(
            "Yanlar kisa olsun");

        return appointmentRepository
            .saveAndFlush(appointment);
    }

    private Appointment createMyAppointment(
            LocalDateTime startDateTime,
            AppointmentStatus status) {

        return createAppointment(
            employee,
            barberService,
            startDateTime,
            status);
    }

    private Appointment createSecondAppointment(
            LocalDateTime startDateTime,
            AppointmentStatus status) {

        return createAppointment(
            secondEmployee,
            barberService,
            startDateTime,
            status);
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }

    private ResultActions getAppointments(

            String token,

            LocalDate startDate,

            LocalDate endDate,

            AppointmentStatus status)
                throws Exception {

        var request = get(BASE_PATH)

            .header(
                "Authorization",
                bearer(token))

            .param(
                "startDate",
                startDate.toString())

            .param(
                "endDate",
                endDate.toString());

        if (status != null) {

            request.param(
                "status",
                status.name());
        }

        return mockMvc.perform(request);
    }

    private ResultActions getAppointment(
            String token,
            Long appointmentId)
                throws Exception {

        return mockMvc.perform(

            get(BASE_PATH + "/" + appointmentId)

                .header(
                    "Authorization",
                    bearer(token)));
    }

    private ResultActions getToday(
            String token)
                throws Exception {

        return mockMvc.perform(

            get(BASE_PATH + "/today")

                .header(
                    "Authorization",
                    bearer(token)));
    }

    private ResultActions getUpcoming(
            String token,
            Integer limit)
                throws Exception {

        var request = get(
            BASE_PATH + "/upcoming")

            .header(
                "Authorization",
                bearer(token));

        if (limit != null) {

            request.param(
                "limit",
                limit.toString());
        }

        return mockMvc.perform(request);
    }

    // ==========================================
    // APPOINTMENT LIST TESTS
    // ==========================================

    // TEST 1

    @Test
    void shouldReturnOwnAppointments()
            throws Exception {

        Appointment appointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].id")
                .value(appointment.getId().intValue()))

            .andExpect(jsonPath("$[0].employeeId")
                .value(employee.getId().intValue()));
    }

    // TEST 2

    @Test
    void shouldExcludeOtherEmployeesAppointments()
            throws Exception {

        Appointment ownAppointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        createSecondAppointment(
            futureDate.atTime(11, 0),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].id")
                .value(
                    ownAppointment.getId().intValue()));
    }

    // TEST 3

    @Test
    void shouldExcludeOtherShopsAppointments()
            throws Exception {

        User otherOwner = createUser(
            "BARBER_OWNER",
            "Diger Isletme Sahibi");

        BarberShop otherShop =
            createShop(otherOwner);

        User otherAccount = createUser(
            "EMPLOYEE",
            "Diger Calisan");

        Employee otherEmployee =
            createEmployee(
                otherShop,
                otherAccount);

        BarberService otherService =
            createService(otherShop);

        createAppointment(
            otherEmployee,
            otherService,
            futureDate.atTime(10, 0),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(0));
    }

    // TEST 4

    @Test
    void shouldFilterAppointmentsByStatus()
            throws Exception {

        Appointment confirmed =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        createMyAppointment(
            futureDate.atTime(11, 0),
            AppointmentStatus.PENDING);

        createMyAppointment(
            futureDate.atTime(12, 0),
            AppointmentStatus.CANCELLED);

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            AppointmentStatus.CONFIRMED)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].id")
                .value(confirmed.getId().intValue()))

            .andExpect(jsonPath("$[0].status")
                .value("CONFIRMED"));
    }

    // TEST 5

    @Test
    void shouldReturnAllStatusesWithoutFilter()
            throws Exception {

        int hour = 9;

        for (AppointmentStatus appointmentStatus
                : AppointmentStatus.values()) {

            createMyAppointment(
                futureDate.atTime(hour++, 0),
                appointmentStatus);
        }

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(AppointmentStatus.values().length));
    }

    // TEST 6

    @Test
    void shouldRespectDateRangeBoundaries()
            throws Exception {

        LocalDate startDate = futureDate;

        LocalDate endDate =
            futureDate.plusDays(2);

        createMyAppointment(
            startDate.minusDays(1).atTime(23, 0),
            AppointmentStatus.CONFIRMED);

        Appointment first =
            createMyAppointment(
                startDate.atStartOfDay(),
                AppointmentStatus.CONFIRMED);

        Appointment last =
            createMyAppointment(
                endDate.atTime(23, 0),
                AppointmentStatus.CONFIRMED);

        createMyAppointment(
            endDate.plusDays(1).atStartOfDay(),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointments(
            employeeToken,
            startDate,
            endDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(2))

            .andExpect(jsonPath("$[0].id")
                .value(first.getId().intValue()))

            .andExpect(jsonPath("$[1].id")
                .value(last.getId().intValue()));
    }

    // TEST 7

    @Test
    void shouldSortAppointmentsChronologically()
            throws Exception {

        Appointment later =
            createMyAppointment(
                futureDate.atTime(15, 0),
                AppointmentStatus.CONFIRMED);

        Appointment earlier =
            createMyAppointment(
                futureDate.atTime(9, 0),
                AppointmentStatus.PENDING);

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(2))

            .andExpect(jsonPath("$[0].id")
                .value(earlier.getId().intValue()))

            .andExpect(jsonPath("$[1].id")
                .value(later.getId().intValue()));
    }

    // TEST 8

    @Test
    void shouldReturnEmptyListWhenNoAppointments()
            throws Exception {

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(0));
    }

    // ==========================================
    // APPOINTMENT DETAIL TESTS
    // ==========================================

    // TEST 9

    @Test
    void shouldReturnOwnAppointmentDetail()
            throws Exception {

        Appointment appointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointment(
            employeeToken,
            appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.id")
                .value(appointment.getId().intValue()))

            .andExpect(jsonPath("$.customerName")
                .value("Ahmet Demir"))

            .andExpect(jsonPath("$.employeeName")
                .value("Mehmet Yilmaz"))

            .andExpect(jsonPath("$.serviceName")
                .value("Sac Kesimi"))

            .andExpect(jsonPath("$.totalPrice")
                .value(300.00))

            .andExpect(jsonPath("$.durationMinutes")
                .value(30))

            .andExpect(jsonPath("$.status")
                .value("CONFIRMED"));
    }

    // TEST 10

    @Test
    void shouldRejectOtherEmployeesAppointment()
            throws Exception {

        Appointment appointment =
            createSecondAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointment(
            employeeToken,
            appointment.getId())

            .andExpect(status().isNotFound())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_FOUND"));
    }

    // TEST 11

    @Test
    void shouldAllowOnlyAssignedEmployee()
            throws Exception {

        Appointment appointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointment(
            employeeToken,
            appointment.getId())

            .andExpect(status().isOk());

        getAppointment(
            secondEmployeeToken,
            appointment.getId())

            .andExpect(status().isNotFound())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_FOUND"));
    }

    // TEST 12

    @Test
    void shouldReturn404ForMissingAppointment()
            throws Exception {

        getAppointment(
            employeeToken,
            Long.MAX_VALUE)

            .andExpect(status().isNotFound())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_FOUND"));
    }

    // TEST 13

    @Test
    void shouldRejectInvalidAppointmentIds()
            throws Exception {

        getAppointment(employeeToken, 0L)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_APPOINTMENT_ID"));

        getAppointment(employeeToken, -1L)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_APPOINTMENT_ID"));
    }

    // ==========================================
    // TODAY APPOINTMENTS TESTS
    // ==========================================

    // TEST 14

    @Test
    void shouldReturnTodayAppointments()
            throws Exception {

        Appointment appointment =
            createMyAppointment(
                today.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getToday(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].id")
                .value(appointment.getId().intValue()));
    }

    // TEST 15

    @Test
    void shouldExcludeYesterdayAndTomorrow()
            throws Exception {

        createMyAppointment(
            today.minusDays(1).atTime(10, 0),
            AppointmentStatus.COMPLETED);

        Appointment todayAppointment =
            createMyAppointment(
                today.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        createMyAppointment(
            today.plusDays(1).atTime(10, 0),
            AppointmentStatus.PENDING);

        flushAndClear();

        getToday(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].id")
                .value(
                    todayAppointment.getId().intValue()));
    }

    // TEST 16

    @Test
    void shouldReturnAllTodayStatuses()
            throws Exception {

        int hour = 9;

        for (AppointmentStatus appointmentStatus
                : AppointmentStatus.values()) {

            createMyAppointment(
                today.atTime(hour++, 0),
                appointmentStatus);
        }

        flushAndClear();

        getToday(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(AppointmentStatus.values().length));
    }

    // TEST 17

    @Test
    void shouldExcludeOtherEmployeesTodayAppointments()
            throws Exception {

        createSecondAppointment(
            today.atTime(10, 0),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getToday(employeeToken)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(0));
    }

    // ==========================================
    // UPCOMING APPOINTMENTS TESTS
    // ==========================================

    // TEST 18

    @Test
    void shouldReturnPendingAndConfirmedUpcoming()
            throws Exception {

        createMyAppointment(
            futureDate.atTime(10, 0),
            AppointmentStatus.PENDING);

        createMyAppointment(
            futureDate.atTime(11, 0),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getUpcoming(employeeToken, null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(2))

            .andExpect(jsonPath("$[0].status")
                .value("PENDING"))

            .andExpect(jsonPath("$[1].status")
                .value("CONFIRMED"));
    }

    // TEST 19

    @Test
    void shouldExcludeNonUpcomingStatuses()
            throws Exception {

        int hour = 9;

        for (AppointmentStatus appointmentStatus
                : AppointmentStatus.values()) {

            createMyAppointment(
                futureDate.atTime(hour++, 0),
                appointmentStatus);
        }

        flushAndClear();

        getUpcoming(employeeToken, null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(2))

            .andExpect(jsonPath("$[0].status")
                .value("PENDING"))

            .andExpect(jsonPath("$[1].status")
                .value("CONFIRMED"));
    }

    // TEST 20

    @Test
    void shouldExcludePastAppointments()
            throws Exception {

        createMyAppointment(
            today.minusDays(1).atTime(10, 0),
            AppointmentStatus.PENDING);

        createMyAppointment(
            today.minusDays(1).atTime(11, 0),
            AppointmentStatus.CONFIRMED);

        Appointment futureAppointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getUpcoming(employeeToken, null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].id")
                .value(
                    futureAppointment.getId().intValue()));
    }

    // TEST 21

    @Test
    void shouldRespectUpcomingLimit()
            throws Exception {

        LocalDateTime start =
            futureDate.atTime(9, 0);

        Appointment first =
            createMyAppointment(
                start,
                AppointmentStatus.PENDING);

        Appointment second =
            createMyAppointment(
                start.plusMinutes(30),
                AppointmentStatus.CONFIRMED);

        createMyAppointment(
            start.plusMinutes(60),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getUpcoming(employeeToken, 2)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(2))

            .andExpect(jsonPath("$[0].id")
                .value(first.getId().intValue()))

            .andExpect(jsonPath("$[1].id")
                .value(second.getId().intValue()));
    }

    // TEST 22

    @Test
    void shouldUseDefaultUpcomingLimitOf20()
            throws Exception {

        LocalDateTime start =
            futureDate.atTime(8, 0);

        for (int i = 0; i < 25; i++) {

            createMyAppointment(
                start.plusMinutes(i * 30L),
                AppointmentStatus.CONFIRMED);
        }

        flushAndClear();

        getUpcoming(employeeToken, null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(20));
    }

    // TEST 23

    @Test
    void shouldExcludeOtherEmployeesUpcoming()
            throws Exception {

        createSecondAppointment(
            futureDate.atTime(10, 0),
            AppointmentStatus.CONFIRMED);

        flushAndClear();

        getUpcoming(employeeToken, null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(0));
    }

    // TEST 24

    @Test
    void shouldSortUpcomingAppointments()
            throws Exception {

        Appointment later =
            createMyAppointment(
                futureDate.atTime(15, 0),
                AppointmentStatus.CONFIRMED);

        Appointment earlier =
            createMyAppointment(
                futureDate.atTime(9, 0),
                AppointmentStatus.PENDING);

        flushAndClear();

        getUpcoming(employeeToken, 100)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(2))

            .andExpect(jsonPath("$[0].id")
                .value(earlier.getId().intValue()))

            .andExpect(jsonPath("$[1].id")
                .value(later.getId().intValue()));
    }

    // ==========================================
    // VALIDATION TESTS
    // ==========================================

    // TEST 25

    @Test
    void shouldRejectMissingStartDate()
            throws Exception {

        mockMvc.perform(

            get(BASE_PATH)

                .header(
                    "Authorization",
                    bearer(employeeToken))

                .param(
                    "endDate",
                    futureDate.toString()))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("MISSING_PARAMETER"));
    }

    // TEST 26

    @Test
    void shouldRejectMissingEndDate()
            throws Exception {

        mockMvc.perform(

            get(BASE_PATH)

                .header(
                    "Authorization",
                    bearer(employeeToken))

                .param(
                    "startDate",
                    futureDate.toString()))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("MISSING_PARAMETER"));
    }

    // TEST 27

    @Test
    void shouldRejectInvalidDateFormat()
            throws Exception {

        mockMvc.perform(

            get(BASE_PATH)

                .header(
                    "Authorization",
                    bearer(employeeToken))

                .param(
                    "startDate",
                    "invalid-date")

                .param(
                    "endDate",
                    futureDate.toString()))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_PARAMETER"));
    }

    // TEST 28

    @Test
    void shouldRejectInvalidStatus()
            throws Exception {

        mockMvc.perform(

            get(BASE_PATH)

                .header(
                    "Authorization",
                    bearer(employeeToken))

                .param(
                    "startDate",
                    futureDate.toString())

                .param(
                    "endDate",
                    futureDate.toString())

                .param(
                    "status",
                    "INVALID_STATUS"))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_PARAMETER"));
    }

    // TEST 29

    @Test
    void shouldRejectReversedDateRange()
            throws Exception {

        getAppointments(
            employeeToken,
            futureDate.plusDays(1),
            futureDate,
            null)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_DATE_RANGE"));
    }

    // TEST 30

    @Test
    void shouldAcceptExactly31Days()
            throws Exception {

        getAppointments(
            employeeToken,
            futureDate,
            futureDate.plusDays(30),
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(0));
    }

    // TEST 31

    @Test
    void shouldRejectDateRangeGreaterThan31Days()
            throws Exception {

        getAppointments(
            employeeToken,
            futureDate,
            futureDate.plusDays(31),
            null)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("DATE_RANGE_TOO_LARGE"));
    }

    // TEST 32

    @Test
    void shouldRejectInvalidUpcomingLimits()
            throws Exception {

        for (Integer limit : new Integer[] {
                0, -1, 101
        }) {

            getUpcoming(employeeToken, limit)

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.code")
                    .value("INVALID_LIMIT"));
        }

        mockMvc.perform(

            get(BASE_PATH + "/upcoming")

                .header(
                    "Authorization",
                    bearer(employeeToken))

                .param("limit", "abc"))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_PARAMETER"));
    }

    // ==========================================
    // SECURITY TESTS
    // ==========================================

    // TEST 33

    @Test
    void shouldRejectRequestsWithoutToken()
            throws Exception {

        mockMvc.perform(

            get(BASE_PATH)

                .param(
                    "startDate",
                    futureDate.toString())

                .param(
                    "endDate",
                    futureDate.toString()))

            .andExpect(status().isUnauthorized())

            .andExpect(jsonPath("$.code")
                .value("UNAUTHORIZED"));

        mockMvc.perform(
            get(BASE_PATH + "/1"))

            .andExpect(status().isUnauthorized());

        mockMvc.perform(
            get(BASE_PATH + "/today"))

            .andExpect(status().isUnauthorized());

        mockMvc.perform(
            get(BASE_PATH + "/upcoming"))

            .andExpect(status().isUnauthorized());
    }

    // TEST 34

    @Test
    void shouldRejectInvalidJwt()
            throws Exception {

        getToday("invalid.jwt.token")

            .andExpect(status().isUnauthorized())

            .andExpect(jsonPath("$.code")
                .value("UNAUTHORIZED"));
    }

    // TEST 35

    @Test
    void shouldRejectNonEmployeeRoles()
            throws Exception {

        User admin = createUser(
            "ADMIN",
            "Test Admin");

        for (User user : new User[] {
                customer,
                owner,
                admin
        }) {

            String token =
                jwtService.generateToken(user);

            getAppointments(
                token,
                futureDate,
                futureDate,
                null)

                .andExpect(status().isForbidden())

                .andExpect(jsonPath("$.code")
                    .value("FORBIDDEN"));

            getAppointment(token, 1L)

                .andExpect(status().isForbidden());

            getToday(token)

                .andExpect(status().isForbidden());

            getUpcoming(token, null)

                .andExpect(status().isForbidden());
        }
    }

    // TEST 36

    @Test
    void shouldRejectInactiveEmployeeAccount()
            throws Exception {

        employeeAccount.setActive(false);

        userRepository.saveAndFlush(
            employeeAccount);

        flushAndClear();

        getToday(employeeToken)

            .andExpect(status().isUnauthorized());

        getUpcoming(employeeToken, null)

            .andExpect(status().isUnauthorized());
    }

    // TEST 37

    @Test
    void shouldRejectInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        flushAndClear();

        getToday(employeeToken)

            .andExpect(status().isUnauthorized());

        getUpcoming(employeeToken, null)

            .andExpect(status().isUnauthorized());
    }

    // TEST 38

    @Test
    void shouldRejectRequiredPasswordChange()
            throws Exception {

        employeeAccount
            .setPasswordChangeRequired(true);

        userRepository.saveAndFlush(
            employeeAccount);

        flushAndClear();

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));

        getAppointment(employeeToken, 1L)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));

        getToday(employeeToken)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));

        getUpcoming(employeeToken, null)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));
    }

    // ==========================================
    // DATA CONSISTENCY AND PRIVACY TESTS
    // ==========================================

    // TEST 39

    @Test
    void shouldPreserveAppointmentSnapshot()
            throws Exception {

        Appointment appointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        barberService.setName(
            "Premium Sac Kesimi");

        barberService.setPrice(
            new BigDecimal("500.00"));

        barberService.setDurationMinutes(60);

        barberServiceRepository.saveAndFlush(
            barberService);

        flushAndClear();

        getAppointment(
            employeeToken,
            appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.serviceName")
                .value("Sac Kesimi"))

            .andExpect(jsonPath("$.totalPrice")
                .value(300.00))

            .andExpect(jsonPath("$.durationMinutes")
                .value(30));

        Appointment savedAppointment =
            appointmentRepository
                .findById(appointment.getId())
                .orElseThrow();

        assertEquals(
            new BigDecimal("300.00"),
            savedAppointment.getTotalPrice());

        assertEquals(
            30,
            savedAppointment.getDurationMinutes());
    }

    // TEST 40

    @Test
    void shouldNotExposeSensitiveCustomerInformation()
            throws Exception {

        Appointment appointment =
            createMyAppointment(
                futureDate.atTime(10, 0),
                AppointmentStatus.CONFIRMED);

        flushAndClear();

        getAppointment(
            employeeToken,
            appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.customerName")
                .value("Ahmet Demir"))

            .andExpect(jsonPath("$.customerEmail")
                .doesNotExist())

            .andExpect(jsonPath("$.customerPhone")
                .doesNotExist())

            .andExpect(jsonPath("$.customerPassword")
                .doesNotExist())

            .andExpect(jsonPath("$.password")
                .doesNotExist())

            .andExpect(jsonPath("$.email")
                .doesNotExist())

            .andExpect(jsonPath("$.phone")
                .doesNotExist())

            .andExpect(jsonPath("$.tokenVersion")
                .doesNotExist())

            .andExpect(jsonPath("$.customer")
                .doesNotExist())

            .andExpect(jsonPath("$.employee")
                .doesNotExist())

            .andExpect(jsonPath("$.user")
                .doesNotExist());

        getAppointments(
            employeeToken,
            futureDate,
            futureDate,
            null)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.length()")
                .value(1))

            .andExpect(jsonPath("$[0].customerEmail")
                .doesNotExist())

            .andExpect(jsonPath("$[0].customerPhone")
                .doesNotExist())

            .andExpect(jsonPath("$[0].password")
                .doesNotExist())

            .andExpect(jsonPath("$[0].customer")
                .doesNotExist());
    }
}