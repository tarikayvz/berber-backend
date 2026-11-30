package com.berberapp.integration;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.BarberService;

import com.berberapp.enums.LeaveType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.BarberServiceRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class EmployeeScheduleApiIntegrationTest
        extends BaseIntegrationTest {

    private static final String BASE_URL =
            "/api/employee";

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private EmployeeWorkingHoursRepository
            workingHoursRepository;

    @Autowired
    private EmployeeServiceAssignmentRepository
            assignmentRepository;

    @Autowired
    private EmployeeLeaveRepository leaveRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;
    private User employeeUser;
    private User otherEmployeeUser;
    private User customer;
    private User admin;

    private BarberShop shop;

    private Employee employee;
    private Employee otherEmployee;

    private String employeeToken;
    private String otherEmployeeToken;

    private LocalDateTime now;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        now = LocalDateTime.now(ZONE_ID)
                .withNano(0);

        owner = createUser("BARBER_OWNER");
        employeeUser = createUser("EMPLOYEE");
        otherEmployeeUser = createUser("EMPLOYEE");
        customer = createUser("CUSTOMER");
        admin = createUser("ADMIN");

        shop = createShop(owner);

        employee = createEmployee(
                employeeUser, shop);

        otherEmployee = createEmployee(
                otherEmployeeUser, shop);

        employeeToken =
                jwtService.generateToken(employeeUser);

        otherEmployeeToken =
                jwtService.generateToken(otherEmployeeUser);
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

    private BarberShop createShop(User shopOwner) {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Integration Test Barber");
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

    private EmployeeWorkingHours createWorkingHours(
            Employee targetEmployee,
            DayOfWeek day,
            boolean workingDay) {

        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

        hours.setEmployee(targetEmployee);
        hours.setDayOfWeek(day);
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

    private BarberService createService(
            String name,
            boolean active) {

        BarberService service = new BarberService();

        service.setName(name);
        service.setDescription("Test Hizmet");
        service.setPrice(new BigDecimal("350.00"));
        service.setDurationMinutes(30);
        service.setActive(active);
        service.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(service);
    }

    private EmployeeServiceAssignment assignService(
            Employee targetEmployee,
            BarberService service) {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(targetEmployee);
        assignment.setService(service);

        return assignmentRepository
                .saveAndFlush(assignment);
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

    private String bearer(String token) {

        return "Bearer " + token;
    }

    // ==========================================
    // SECURITY TESTS - 12
    // ==========================================

    @Test
    void shouldAllowAuthenticatedEmployee()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectMissingToken()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/working-hours"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInvalidToken()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectCustomerRole()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(jwtService
                                .generateToken(customer))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectOwnerRole()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(jwtService
                                .generateToken(owner))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectAdminRole()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(jwtService
                                .generateToken(admin))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectInactiveUser()
            throws Exception {

        employeeUser.setActive(false);

        userRepository.saveAndFlush(employeeUser);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRequiredPasswordChange()
            throws Exception {

        employeeUser.setPasswordChangeRequired(true);

        userRepository.saveAndFlush(employeeUser);

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code")
                        .value("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    void shouldRejectOldTokenVersion()
            throws Exception {

        employeeUser.incrementTokenVersion();

        userRepository.saveAndFlush(employeeUser);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowNewTokenVersion()
            throws Exception {

        employeeUser.incrementTokenVersion();

        userRepository.saveAndFlush(employeeUser);

        String newToken =
                jwtService.generateToken(employeeUser);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(newToken)))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectUnlinkedEmployeeAccount()
            throws Exception {

        User unlinkedUser = createUser("EMPLOYEE");

        String token =
                jwtService.generateToken(unlinkedUser);

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // WORKING HOURS TESTS - 10
    // ==========================================

    @Test
    void shouldReturnOwnWorkingHours()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.MONDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(employee.getId()))
                .andExpect(jsonPath("$[0].dayOfWeek")
                        .value("MONDAY"))
                .andExpect(jsonPath("$[0].workingDay")
                        .value(true));
    }

    @Test
    void shouldReturnEmptyWorkingHours()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldSortWorkingHours()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.SUNDAY, false);

        createWorkingHours(
                employee, DayOfWeek.FRIDAY, true);

        createWorkingHours(
                employee, DayOfWeek.MONDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].dayOfWeek")
                        .value("MONDAY"))
                .andExpect(jsonPath("$[1].dayOfWeek")
                        .value("FRIDAY"))
                .andExpect(jsonPath("$[2].dayOfWeek")
                        .value("SUNDAY"));
    }

    @Test
    void shouldNotReturnOtherEmployeeWorkingHours()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.MONDAY, true);

        createWorkingHours(
                otherEmployee, DayOfWeek.TUESDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(employee.getId()))
                .andExpect(jsonPath("$[0].dayOfWeek")
                        .value("MONDAY"));
    }

    @Test
    void shouldReturnTodayWorkingHours()
            throws Exception {

        DayOfWeek today =
                LocalDate.now(ZONE_ID).getDayOfWeek();

        createWorkingHours(employee, today, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours/today")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayOfWeek")
                        .value(today.name()))
                .andExpect(jsonPath("$.workingDay")
                        .value(true));
    }

    @Test
    void shouldReturn404WhenTodayNotConfigured()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/working-hours/today")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("WORKING_HOURS_NOT_FOUND"));
    }

    @Test
    void shouldReturnWorkingHoursByDay()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.WEDNESDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours/WEDNESDAY")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayOfWeek")
                        .value("WEDNESDAY"))
                .andExpect(jsonPath("$.startTime")
                        .value(startsWith("09:00")))
                .andExpect(jsonPath("$.endTime")
                        .value(startsWith("18:00")));
    }

    @Test
    void shouldReturnNonWorkingDay()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.SUNDAY, false);

        mockMvc.perform(
                get(BASE_URL + "/working-hours/SUNDAY")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workingDay")
                        .value(false))
                .andExpect(jsonPath("$.startTime")
                        .doesNotExist())
                .andExpect(jsonPath("$.endTime")
                        .doesNotExist());
    }

    @Test
    void shouldRejectInvalidDay()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/working-hours/INVALID")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldNotReturnOtherEmployeeDay()
            throws Exception {

        createWorkingHours(
                otherEmployee, DayOfWeek.FRIDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours/FRIDAY")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("WORKING_HOURS_NOT_FOUND"));
    }

    // ==========================================
    // SERVICE TESTS - 9
    // ==========================================

    @Test
    void shouldReturnOwnAssignedServices()
            throws Exception {

        BarberService service =
                createService("Sac Kesimi", true);

        assignService(employee, service);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].serviceId")
                        .value(service.getId()))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(employee.getId()))
                .andExpect(jsonPath("$[0].serviceName")
                        .value("Sac Kesimi"))
                .andExpect(jsonPath("$[0].price")
                        .value(350.0))
                .andExpect(jsonPath("$[0].durationMinutes")
                        .value(30));
    }

    @Test
    void shouldReturnEmptyAssignedServices()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldReturnInactiveAssignedService()
            throws Exception {

        BarberService service =
                createService("Pasif Hizmet", false);

        assignService(employee, service);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].active")
                        .value(false));
    }

    @Test
    void shouldSortAssignedServicesByName()
            throws Exception {

        BarberService serviceZ =
                createService("Z Hizmeti", true);

        BarberService serviceA =
                createService("A Hizmeti", true);

        assignService(employee, serviceZ);
        assignService(employee, serviceA);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].serviceName")
                        .value("A Hizmeti"))
                .andExpect(jsonPath("$[1].serviceName")
                        .value("Z Hizmeti"));
    }

    @Test
    void shouldNotReturnOtherEmployeeServices()
            throws Exception {

        BarberService ownService =
                createService("Own Service", true);

        BarberService otherService =
                createService("Other Service", true);

        assignService(employee, ownService);

        assignService(otherEmployee, otherService);

        mockMvc.perform(
                get(BASE_URL + "/services")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].serviceId")
                        .value(ownService.getId()));
    }

    @Test
    void shouldReturnOwnServiceDetail()
            throws Exception {

        BarberService service =
                createService("Sac Kesimi", true);

        EmployeeServiceAssignment assignment =
                assignService(employee, service);

        mockMvc.perform(
                get(BASE_URL + "/services/"
                        + service.getId())
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentId")
                        .value(assignment.getId()))
                .andExpect(jsonPath("$.serviceId")
                        .value(service.getId()))
                .andExpect(jsonPath("$.active")
                        .value(true));
    }

    @Test
    void shouldRejectUnassignedServiceDetail()
            throws Exception {

        BarberService service =
                createService("Other Service", true);

        assignService(otherEmployee, service);

        mockMvc.perform(
                get(BASE_URL + "/services/"
                        + service.getId())
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("SERVICE_NOT_FOUND"));
    }

    @Test
    void shouldRejectZeroServiceId()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/services/0")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_SERVICE_ID"));
    }

    @Test
    void shouldRejectNegativeServiceId()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/services/-1")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_SERVICE_ID"));
    }

    // ==========================================
    // LEAVE TESTS - 14
    // ==========================================

    @Test
    void shouldReturnOwnLeaves()
            throws Exception {

        EmployeeLeave leave = createLeave(
                employee,
                now.plusDays(1),
                now.plusDays(2));

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id")
                        .value(leave.getId()))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(employee.getId()))
                .andExpect(jsonPath("$[0].leaveType")
                        .value("ANNUAL_LEAVE"))
                .andExpect(jsonPath("$[0].reason")
                        .value("Test izin"))
                .andExpect(jsonPath("$[0].status")
                        .value("UPCOMING"));
    }

    @Test
    void shouldReturnEmptyLeaves()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldReturnPastLeave()
            throws Exception {

        createLeave(
                employee,
                now.minusDays(5),
                now.minusDays(3));

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status")
                        .value("PAST"));
    }

    @Test
    void shouldReturnCurrentLeave()
            throws Exception {

        createLeave(
                employee,
                now.minusDays(1),
                now.plusDays(1));

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status")
                        .value("CURRENT"));
    }

    @Test
    void shouldReturnUpcomingLeave()
            throws Exception {

        createLeave(
                employee,
                now.plusDays(2),
                now.plusDays(3));

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status")
                        .value("UPCOMING"));
    }

    @Test
    void shouldSortLeavesByStartDate()
            throws Exception {

        createLeave(
                employee,
                now.plusDays(3),
                now.plusDays(4));

        createLeave(
                employee,
                now.minusDays(5),
                now.minusDays(4));

        createLeave(
                employee,
                now.minusDays(1),
                now.plusDays(1));

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].status")
                        .value("PAST"))
                .andExpect(jsonPath("$[1].status")
                        .value("CURRENT"))
                .andExpect(jsonPath("$[2].status")
                        .value("UPCOMING"));
    }

    @Test
    void shouldNotReturnOtherEmployeeLeaves()
            throws Exception {

        EmployeeLeave ownLeave = createLeave(
                employee,
                now.plusDays(1),
                now.plusDays(2));

        createLeave(
                otherEmployee,
                now.plusDays(3),
                now.plusDays(4));

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id")
                        .value(ownLeave.getId()));
    }

    @Test
    void shouldReturnOnlyUpcomingLeaves()
            throws Exception {

        createLeave(
                employee,
                now.minusDays(5),
                now.minusDays(3));

        createLeave(
                employee,
                now.minusDays(1),
                now.plusDays(1));

        EmployeeLeave upcoming = createLeave(
                employee,
                now.plusDays(3),
                now.plusDays(4));

        createLeave(
                otherEmployee,
                now.plusDays(2),
                now.plusDays(3));

        mockMvc.perform(
                get(BASE_URL + "/leaves/upcoming")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id")
                        .value(upcoming.getId()))
                .andExpect(jsonPath("$[0].status")
                        .value("UPCOMING"));
    }

    @Test
    void shouldReturnEmptyUpcomingLeaves()
            throws Exception {

        createLeave(
                employee,
                now.minusDays(5),
                now.minusDays(3));

        mockMvc.perform(
                get(BASE_URL + "/leaves/upcoming")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldReturnOnlyCurrentLeaves()
            throws Exception {

        createLeave(
                employee,
                now.minusDays(5),
                now.minusDays(3));

        EmployeeLeave current = createLeave(
                employee,
                now.minusDays(1),
                now.plusDays(1));

        createLeave(
                employee,
                now.plusDays(3),
                now.plusDays(4));

        createLeave(
                otherEmployee,
                now.minusDays(1),
                now.plusDays(1));

        mockMvc.perform(
                get(BASE_URL + "/leaves/current")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id")
                        .value(current.getId()))
                .andExpect(jsonPath("$[0].status")
                        .value("CURRENT"));
    }

    @Test
    void shouldReturnEmptyCurrentLeaves()
            throws Exception {

        createLeave(
                employee,
                now.plusDays(2),
                now.plusDays(3));

        mockMvc.perform(
                get(BASE_URL + "/leaves/current")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldReturnOwnLeaveDetail()
            throws Exception {

        EmployeeLeave leave = createLeave(
                employee,
                now.plusDays(1),
                now.plusDays(2));

        mockMvc.perform(
                get(BASE_URL + "/leaves/"
                        + leave.getId())
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(leave.getId()))
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId()))
                .andExpect(jsonPath("$.status")
                        .value("UPCOMING"));
    }

    @Test
    void shouldRejectOtherEmployeeLeaveDetail()
            throws Exception {

        EmployeeLeave leave = createLeave(
                otherEmployee,
                now.plusDays(1),
                now.plusDays(2));

        mockMvc.perform(
                get(BASE_URL + "/leaves/"
                        + leave.getId())
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("LEAVE_NOT_FOUND"));
    }

    @Test
    void shouldRejectInvalidLeaveId()
            throws Exception {

        mockMvc.perform(
                get(BASE_URL + "/leaves/0")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_LEAVE_ID"));
    }

    // ==========================================
    // PRIVACY AND HTTP METHOD TESTS - 5
    // ==========================================

    @Test
    void shouldNotExposeSensitiveUserInformation()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.MONDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].email")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].user")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].tokenVersion")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].employee")
                        .doesNotExist());
    }

    @Test
    void shouldKeepEmployeesIsolated()
            throws Exception {

        createWorkingHours(
                employee, DayOfWeek.MONDAY, true);

        createWorkingHours(
                otherEmployee, DayOfWeek.FRIDAY, true);

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(employee.getId()));

        mockMvc.perform(
                get(BASE_URL + "/working-hours")
                .header("Authorization",
                        bearer(otherEmployeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(otherEmployee.getId()));
    }

    @Test
    void shouldRejectWorkingHoursModification()
            throws Exception {

        EmployeeWorkingHours hours =
                createWorkingHours(
                        employee,
                        DayOfWeek.MONDAY,
                        true);

        mockMvc.perform(
                put(BASE_URL + "/working-hours/MONDAY")
                .header("Authorization",
                        bearer(employeeToken))
                .contentType("application/json")
                .content("""
                    {
                        "startTime": "08:00",
                        "endTime": "20:00",
                        "workingDay": true
                    }
                    """))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(
                get(BASE_URL + "/working-hours/MONDAY")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(hours.getId()))
                .andExpect(jsonPath("$.startTime")
                        .value(startsWith("09:00")));
    }

    @Test
    void shouldRejectEmployeeServiceDeletion()
            throws Exception {

        BarberService service =
                createService("Sac Kesimi", true);

        assignService(employee, service);

        mockMvc.perform(
                delete(BASE_URL + "/services/"
                        + service.getId())
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(
                get(BASE_URL + "/services/"
                        + service.getId())
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectEmployeeLeaveCreation()
            throws Exception {

        mockMvc.perform(
                post(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken))
                .contentType("application/json")
                .content("""
                    {
                        "leaveType": "ANNUAL_LEAVE",
                        "reason": "Test izin"
                    }
                    """))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(
                get(BASE_URL + "/leaves")
                .header("Authorization",
                        bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}