package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.LeaveType;
import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class EmployeeLeaveApiIntegrationTest
        extends BaseIntegrationTest {

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String LEAVE_URL =
            "/api/owner/employees/{employeeId}/leaves";

    private static final String LEAVE_DETAIL_URL =
            "/api/owner/leaves/{leaveId}";

    private static final String LEAVE_UPDATE_URL =
            LEAVE_URL + "/{leaveId}";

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
    private EmployeeLeaveRepository leaveRepository;

    @Autowired
    private EmployeeServiceAssignmentRepository assignmentRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;

    private User anotherOwner;

    private User customer;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private Employee anotherEmployee;

    private BarberService service;

    private String ownerToken;

    private String customerToken;

    private LocalDateTime futureStart;

    private LocalDateTime futureEnd;

    // ==========================================
    // TEST VERILERINI HAZIRLA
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

        shop = createShop(
                owner,
                "Elite Test Barber");

        anotherShop = createShop(
                anotherOwner,
                "Diger Test Barber");

        employee = createEmployee(
                shop,
                "Mehmet Yilmaz");

        anotherEmployee = createEmployee(
                anotherShop,
                "Ali Demir");

        service = createService(shop);

        createAssignment(employee, service);

        ownerToken =
                jwtService.generateToken(owner);

        customerToken =
                jwtService.generateToken(customer);

        futureStart = LocalDateTime.now(ZONE_ID)
                .plusDays(7)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        futureEnd = futureStart.plusHours(2);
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

    private BarberShop createShop(
            User owner,
            String name) {

        BarberShop shop = new BarberShop();

        shop.setName(name);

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

    private EmployeeLeave createLeave(
            Employee employee,
            LeaveType leaveType,
            LocalDateTime start,
            LocalDateTime end) {

        EmployeeLeave leave = new EmployeeLeave();

        leave.setEmployee(employee);

        leave.setLeaveType(leaveType);

        leave.setStartDateTime(start);

        leave.setEndDateTime(end);

        leave.setReason("Test izin kaydi");

        return leaveRepository.saveAndFlush(leave);
    }

    private Appointment createAppointment(
            LocalDateTime start) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(shop);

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

        appointment.setStatus(
                AppointmentStatus.CONFIRMED);

        appointment.setCustomerNote("Test randevusu");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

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
                "Kisisel isler");
    }

    private EmployeeLeave getLeave(Long leaveId) {

        return leaveRepository
                .findById(leaveId)
                .orElseThrow();
    }

    // ==========================================
    // 1. YILLIK IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateAnnualLeave()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.ANNUAL_LEAVE,
                        futureStart,
                        futureStart.plusDays(5),
                        "Yillik izin")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.leaveType")
                        .value("ANNUAL_LEAVE"));

        var leaves = leaveRepository
                .findByEmployeeId(employee.getId());

        assertEquals(1, leaves.size());

        assertEquals(
                LeaveType.ANNUAL_LEAVE,
                leaves.get(0).getLeaveType());

        assertEquals(
                futureStart,
                leaves.get(0).getStartDateTime());

        assertEquals(
                futureStart.plusDays(5),
                leaves.get(0).getEndDateTime());
    }

    // ==========================================
    // 2. HASTALIK IZNI OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateSickLeave()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.SICK_LEAVE,
                        futureStart,
                        futureStart.plusDays(2),
                        "Saglik nedeniyle izin")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leaveType")
                        .value("SICK_LEAVE"));

        assertEquals(
                1,
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .size());
    }

    // ==========================================
    // 3. KISISEL IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldCreatePersonalLeave()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.PERSONAL_LEAVE,
                        futureStart,
                        futureEnd,
                        "Kisisel nedenler")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leaveType")
                        .value("PERSONAL_LEAVE"));
    }

    // ==========================================
    // 4. SAATLIK IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateHourlyLeave()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leaveType")
                        .value("HOURLY_LEAVE"))
                .andExpect(jsonPath("$.reason")
                        .value("Kisisel isler"));

        var leave = leaveRepository
                .findByEmployeeId(employee.getId())
                .get(0);

        assertEquals(
                futureStart,
                leave.getStartDateTime());

        assertEquals(
                futureEnd,
                leave.getEndDateTime());
    }

    // ==========================================
    // 5. CALISANIN IZINLERINI LISTELEME
    // ==========================================

    @Test
    void shouldListEmployeeLeaves()
            throws Exception {

        createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        createLeave(
                employee,
                LeaveType.ANNUAL_LEAVE,
                futureStart.plusDays(2),
                futureEnd.plusDays(3));

        createLeave(
                anotherEmployee,
                LeaveType.PERSONAL_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(get(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(2))
                .andExpect(jsonPath("$[*].leaveType")
                        .value(org.hamcrest.Matchers
                                .containsInAnyOrder(
                                        "HOURLY_LEAVE",
                                        "ANNUAL_LEAVE")));
    }

    // ==========================================
    // 6. IZIN DETAYINI GETIRME
    // ==========================================

    @Test
    void shouldGetLeaveById()
            throws Exception {

        EmployeeLeave leave = createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(get(
                LEAVE_DETAIL_URL,
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(leave.getId().intValue()))
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.employeeName")
                        .value("Mehmet Yilmaz"))
                .andExpect(jsonPath("$.leaveType")
                        .value("HOURLY_LEAVE"));
    }

    // ==========================================
    // 7. IZIN GUNCELLEME
    // ==========================================

    @Test
    void shouldUpdateLeave()
            throws Exception {

        EmployeeLeave leave = createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(put(
                LEAVE_UPDATE_URL,
                employee.getId(),
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.PERSONAL_LEAVE,
                        futureStart.plusMinutes(30),
                        futureEnd.plusHours(1),
                        "Guncellenmis izin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(leave.getId().intValue()))
                .andExpect(jsonPath("$.leaveType")
                        .value("PERSONAL_LEAVE"))
                .andExpect(jsonPath("$.reason")
                        .value("Guncellenmis izin"));

        EmployeeLeave updated = getLeave(leave.getId());

        assertEquals(
                LeaveType.PERSONAL_LEAVE,
                updated.getLeaveType());

        assertEquals(
                futureStart.plusMinutes(30),
                updated.getStartDateTime());

        assertEquals(
                futureEnd.plusHours(1),
                updated.getEndDateTime());

        assertEquals(
                1,
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .size());
    }

    // ==========================================
    // 8. IZIN SILME
    // ==========================================

    @Test
    void shouldDeleteLeave()
            throws Exception {

        EmployeeLeave leave = createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(delete(
                LEAVE_UPDATE_URL,
                employee.getId(),
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNoContent());

        assertFalse(
                leaveRepository.existsById(
                        leave.getId()));

        assertTrue(
                employeeRepository.existsById(
                        employee.getId()));
    }

    // ==========================================
    // 9. OLMAYAN IZNI SORGULAMA
    // ==========================================

    @Test
    void shouldRejectUnknownLeave()
            throws Exception {

        mockMvc.perform(get(
                LEAVE_DETAIL_URL,
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404));
    }

    // ==========================================
    // 10. OLMAYAN CALISANA IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldRejectUnknownEmployee()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 11. PASIF CALISANA IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldRejectLeaveForInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isBadRequest());

        assertTrue(
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .isEmpty());
    }

    // ==========================================
    // 12. GECMIS TARIHLI IZIN
    // ==========================================

    @Test
    void shouldRejectPastLeave()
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
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        past,
                        past.plusHours(2),
                        "Gecmis izin")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 13. BASLANGIC VE BITIS ESIT
    // ==========================================

    @Test
    void shouldRejectEqualStartAndEnd()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        futureStart,
                        futureStart,
                        "Gecersiz izin")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 14. BITIS BASLANGICTAN ONCE
    // ==========================================

    @Test
    void shouldRejectInvalidDateRange()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        futureEnd,
                        futureStart,
                        "Gecersiz izin")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 15. BOS IZIN TURU
    // ==========================================

    @Test
    void shouldRejectMissingLeaveType()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        null,
                        futureStart,
                        futureEnd,
                        "Test izin")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 16. BOS BASLANGIC TARIHI
    // ==========================================

    @Test
    void shouldRejectMissingStartDateTime()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        null,
                        futureEnd,
                        "Test izin")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 17. BOS BITIS TARIHI
    // ==========================================

    @Test
    void shouldRejectMissingEndDateTime()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        futureStart,
                        null,
                        "Test izin")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 18. CAKISAN IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldRejectOverlappingLeave()
            throws Exception {

        createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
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
                        .findByEmployeeId(employee.getId())
                        .size());
    }

    // ==========================================
    // 19. CAKISMAYAN IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldAllowNonOverlappingLeave()
            throws Exception {

        createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        futureEnd,
                        futureEnd.plusHours(2),
                        "Ikinci izin")))
                .andExpect(status().isCreated());

        assertEquals(
                2,
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .size());
    }

    // ==========================================
    // 20. RANDEVUYLA CAKISAN IZIN
    // ==========================================

    @Test
    void shouldRejectLeaveConflictingWithAppointment()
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
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("LEAVE_APPOINTMENT_CONFLICT"));

        assertTrue(
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .isEmpty());

        Appointment unchanged =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                unchanged.getStatus());
    }

    // ==========================================
    // 21. RANDEVUYLA CAKISMAYAN IZIN
    // ==========================================

    @Test
    void shouldAllowLeaveWithoutAppointmentConflict()
            throws Exception {

        Appointment appointment =
                createAppointment(futureEnd);

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isCreated());

        assertEquals(
                1,
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .size());

        assertEquals(
                AppointmentStatus.CONFIRMED,
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow()
                        .getStatus());
    }

    // ==========================================
    // 22. GUNCELLEMEDE IZIN CAKISMASI
    // ==========================================

    @Test
    void shouldRejectUpdatingLeaveToOverlappingRange()
            throws Exception {

        EmployeeLeave firstLeave = createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                futureEnd.plusHours(2),
                futureEnd.plusHours(4));

        mockMvc.perform(put(
                LEAVE_UPDATE_URL,
                employee.getId(),
                firstLeave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.HOURLY_LEAVE,
                        futureStart,
                        futureEnd.plusHours(3),
                        "Cakisan guncelleme")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("OVERLAPPING_LEAVE"));

        EmployeeLeave unchanged =
                getLeave(firstLeave.getId());

        assertEquals(
                futureStart,
                unchanged.getStartDateTime());

        assertEquals(
                futureEnd,
                unchanged.getEndDateTime());
    }

    // ==========================================
    // 23. BASLAMIS IZNI GUNCELLEME
    // ==========================================

    @Test
    void shouldRejectUpdatingStartedLeave()
            throws Exception {

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        EmployeeLeave leave = createLeave(
                employee,
                LeaveType.HOURLY_LEAVE,
                now.minusHours(1),
                now.plusHours(1));

        mockMvc.perform(put(
                LEAVE_UPDATE_URL,
                employee.getId(),
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("LEAVE_ALREADY_STARTED"));
    }

    // ==========================================
    // 24. BASLAMIS IZNI SILME
    // ==========================================

    @Test
    void shouldRejectDeletingStartedLeave()
            throws Exception {

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        EmployeeLeave leave = createLeave(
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
    }

    // ==========================================
    // 25. BASKA ISLETMEYE IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldPreventCreatingLeaveForAnotherOwner()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isNotFound());

        assertTrue(
                leaveRepository
                        .findByEmployeeId(
                                anotherEmployee.getId())
                        .isEmpty());
    }

    // ==========================================
    // 26. BASKA ISLETMENIN IZINLERINI LISTELEME
    // ==========================================

    @Test
    void shouldPreventListingAnotherOwnersLeaves()
            throws Exception {

        createLeave(
                anotherEmployee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(get(
                LEAVE_URL,
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 27. BASKA ISLETMENIN IZIN DETAYI
    // ==========================================

    @Test
    void shouldPreventViewingAnotherOwnersLeave()
            throws Exception {

        EmployeeLeave leave = createLeave(
                anotherEmployee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(get(
                LEAVE_DETAIL_URL,
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 28. BASKA ISLETMENIN IZNINI GUNCELLEME
    // ==========================================

    @Test
    void shouldPreventUpdatingAnotherOwnersLeave()
            throws Exception {

        EmployeeLeave leave = createLeave(
                anotherEmployee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(put(
                LEAVE_UPDATE_URL,
                anotherEmployee.getId(),
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(leaveJson(
                        LeaveType.ANNUAL_LEAVE,
                        futureStart.plusDays(1),
                        futureEnd.plusDays(2),
                        "Yetkisiz guncelleme")))
                .andExpect(status().isNotFound());

        EmployeeLeave unchanged =
                getLeave(leave.getId());

        assertEquals(
                LeaveType.HOURLY_LEAVE,
                unchanged.getLeaveType());

        assertEquals(
                futureStart,
                unchanged.getStartDateTime());
    }

    // ==========================================
    // 29. BASKA ISLETMENIN IZNINI SILME
    // ==========================================

    @Test
    void shouldPreventDeletingAnotherOwnersLeave()
            throws Exception {

        EmployeeLeave leave = createLeave(
                anotherEmployee,
                LeaveType.HOURLY_LEAVE,
                futureStart,
                futureEnd);

        mockMvc.perform(delete(
                LEAVE_UPDATE_URL,
                anotherEmployee.getId(),
                leave.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());

        assertTrue(
                leaveRepository.existsById(
                        leave.getId()));
    }

    // ==========================================
    // 30. MUSTERI YETKI KONTROLU
    // ==========================================

    @Test
    void shouldPreventCustomerFromCreatingLeave()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403));

        assertTrue(
                leaveRepository
                        .findByEmployeeId(employee.getId())
                        .isEmpty());
    }

    // ==========================================
    // 31. TOKEN OLMADAN IZIN OLUSTURMA
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedLeaveCreation()
            throws Exception {

        mockMvc.perform(post(
                LEAVE_URL,
                employee.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLeaveJson()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status")
                        .value(401));
    }
}