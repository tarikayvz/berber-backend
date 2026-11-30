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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.LeaveType;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class CustomerAppointmentAuditIntegrationTest
        extends BaseIntegrationTest {

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String AVAILABILITY_URL =
            "/api/customer/availability";

    private static final String APPOINTMENT_URL =
            "/api/customer/appointments";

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
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private EmployeeServiceAssignmentRepository assignmentRepository;

    @Autowired
    private EmployeeWorkingHoursRepository workingHoursRepository;

    @Autowired
    private EmployeeLeaveRepository leaveRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;

    private User customer;

    private User anotherCustomer;

    private BarberShop shop;

    private Employee employee;

    private Employee secondEmployee;

    private BarberService service;

    private String ownerToken;

    private String customerToken;

    private String anotherCustomerToken;

    private LocalDate appointmentDate;

    private LocalDateTime appointmentStart;

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Test Berber Sahibi",
                "BARBER_OWNER");

        customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        anotherCustomer = createUser(
                "Diger Musteri",
                "CUSTOMER");

        shop = createShop(owner);

        employee = createEmployee(
                shop,
                "Mehmet Yilmaz");

        secondEmployee = createEmployee(
                shop,
                "Ali Demir");

        service = createService(shop);

        createAssignment(employee, service);

        createAssignment(secondEmployee, service);

        appointmentDate =
                LocalDate.now(ZONE_ID).plusDays(7);

        appointmentStart =
                appointmentDate.atTime(10, 0);

        createWorkingHours(employee);

        createWorkingHours(secondEmployee);

        ownerToken =
                jwtService.generateToken(owner);

        customerToken =
                jwtService.generateToken(customer);

        anotherCustomerToken =
                jwtService.generateToken(anotherCustomer);
    }

    // ==========================================
    // HELPER METHODS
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

        return userRepository.saveAndFlush(user);
    }

    private BarberShop createShop(User owner) {

        BarberShop shop = new BarberShop();

        shop.setName("Elite Test Barber");

        shop.setCity("Samsun");

        shop.setDistrict("Atakum");

        shop.setAddress("Test Mahallesi No 10");

        shop.setPhone("05551234567");

        shop.setDescription("Test isletmesi");

        shop.setOwner(owner);

        return barberShopRepository.saveAndFlush(shop);
    }

    private Employee createEmployee(
            BarberShop shop,
            String name) {

        Employee employee = new Employee();

        employee.setName(name);

        employee.setPhone("05559876543");

        employee.setSpecialization("Sac ve sakal");

        employee.setDescription("Test calisani");

        employee.setActive(true);

        employee.setBarberShop(shop);

        return employeeRepository.saveAndFlush(employee);
    }

    private BarberService createService(
            BarberShop shop) {

        BarberService service = new BarberService();

        service.setName("Sac Kesimi");

        service.setDescription("Test hizmeti");

        service.setPrice(new BigDecimal("300.00"));

        service.setDurationMinutes(30);

        service.setActive(true);

        service.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(service);
    }

    private void createAssignment(
            Employee employee,
            BarberService service) {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(employee);

        assignment.setService(service);

        assignmentRepository.saveAndFlush(assignment);
    }

    private void createWorkingHours(Employee employee) {

        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

        hours.setEmployee(employee);

        hours.setDayOfWeek(
                appointmentDate.getDayOfWeek());

        hours.setStartTime(LocalTime.of(9, 0));

        hours.setEndTime(LocalTime.of(17, 0));

        hours.setWorkingDay(true);

        workingHoursRepository.saveAndFlush(hours);
    }

    private void createLeave(
            LocalDateTime start,
            LocalDateTime end) {

        EmployeeLeave leave = new EmployeeLeave();

        leave.setEmployee(employee);

        leave.setLeaveType(LeaveType.HOURLY_LEAVE);

        leave.setStartDateTime(start);

        leave.setEndDateTime(end);

        leave.setReason("Test izin kaydi");

        leaveRepository.saveAndFlush(leave);
    }

    private Appointment createAppointment(
            User customer,
            Employee employee,
            LocalDateTime start,
            AppointmentStatus status) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(
                employee.getBarberShop());

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(service.getName());

        appointment.setTotalPrice(service.getPrice());

        appointment.setDurationMinutes(
                service.getDurationMinutes());

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(
                start.plusMinutes(
                        service.getDurationMinutes()));

        appointment.setStatus(status);

        appointment.setCustomerNote("Test randevusu");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String appointmentJson(
            Long employeeId,
            Long serviceId,
            LocalDateTime start) {

        String startValue = start == null
                ? "null"
                : "\"" + start + "\"";

        return """
                {
                    "employeeId": %s,
                    "serviceId": %s,
                    "startDateTime": %s,
                    "customerNote": "Test randevusu"
                }
                """.formatted(
                        employeeId,
                        serviceId,
                        startValue);
    }

    private String cancellationJson(String reason) {

        return """
                {
                    "reason": "%s"
                }
                """.formatted(reason);
    }

    private ResultActions requestAvailability(
            Long employeeId,
            Long serviceId,
            LocalDate date) throws Exception {

        return mockMvc.perform(get(AVAILABILITY_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .param(
                        "employeeId",
                        employeeId.toString())
                .param(
                        "serviceId",
                        serviceId.toString())
                .param(
                        "date",
                        date.toString()));
    }

    private ResultActions bookAppointment(
            String token,
            Long employeeId,
            Long serviceId,
            LocalDateTime start) throws Exception {

        return mockMvc.perform(post(APPOINTMENT_URL)
                .header(
                        "Authorization",
                        bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(appointmentJson(
                        employeeId,
                        serviceId,
                        start)));
    }

    private ResultActions cancelAppointment(
            String token,
            Long appointmentId,
            String reason) throws Exception {

        return mockMvc.perform(patch(
                APPOINTMENT_URL + "/{id}/cancel",
                appointmentId)
                .header(
                        "Authorization",
                        bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cancellationJson(reason)));
    }

    private Appointment getAppointment(Long id) {

        return appointmentRepository
                .findById(id)
                .orElseThrow();
    }

    // ==========================================
    // 1. MUSAIT SAATLERI SORGULAMA
    // ==========================================


    @Autowired private com.berberapp.repository.AuditLogRepository auditRepository;
    private void auditEvent(Long actor, String role, String action, String type, Long target, String reason, int count) {
        var rows = auditRepository.findAll((root, q, cb) -> cb.and(
            cb.equal(root.get("action"), com.berberapp.enums.AuditAction.valueOf(action)),
            cb.equal(root.get("targetType"), type), cb.equal(root.get("targetId"), target)));
        assertEquals(count, rows.size(), action);
        for (var row : rows) {
            assertEquals(actor, row.getActorUserId());
            assertEquals(role, row.getActorRole());
            assertEquals(com.berberapp.enums.AuditOutcome.SUCCESS, row.getOutcome());
            assertEquals(reason, row.getReasonCode());
            assertNotNull(row.getCreatedAt());
        }
    }

    @Test
    void shouldCreateAppointmentSuccessfully()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.customerId")
                        .value(customer.getId().intValue()))
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.serviceName")
                        .value("Sac Kesimi"))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.totalPrice")
                        .value(300.0))
                .andExpect(jsonPath("$.durationMinutes")
                        .value(30));

        var appointments = appointmentRepository
                .findByCustomerIdOrderByStartDateTimeDesc(
                        customer.getId());

        assertEquals(1, appointments.size());

        Appointment saved = appointments.get(0);

        assertEquals(
                appointmentStart,
                saved.getStartDateTime());

        assertEquals(
                appointmentStart.plusMinutes(30),
                saved.getEndDateTime());

        assertEquals(
                AppointmentStatus.PENDING,
                saved.getStatus());
        auditEvent(customer.getId(), "CUSTOMER", "APPOINTMENT_CREATED", "APPOINTMENT", saved.getId(), null, 1);
    }

    @Test
    void shouldCancelPendingAppointment()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.PENDING);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "Planlarim degisti")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason")
                        .value("Planlarim degisti"));

        Appointment cancelled =
                getAppointment(appointment.getId());

        assertEquals(
                AppointmentStatus.CANCELLED,
                cancelled.getStatus());

        assertEquals(
                "Planlarim degisti",
                cancelled.getCancellationReason());
        auditEvent(customer.getId(), "CUSTOMER", "APPOINTMENT_CANCELLED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldPreventCancellingAnotherCustomerAppointment()
            throws Exception {

        Appointment appointment = createAppointment(
                anotherCustomer,
                employee,
                appointmentStart,
                AppointmentStatus.CONFIRMED);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "Yetkisiz iptal")
                .andExpect(status().isNotFound());

        assertEquals(
                AppointmentStatus.CONFIRMED,
                getAppointment(appointment.getId())
                        .getStatus());
        auditEvent(customer.getId(), "CUSTOMER", "APPOINTMENT_CANCELLED", "APPOINTMENT", appointment.getId(), null, 0);
    }
}
