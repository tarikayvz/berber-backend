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
class CustomerAppointmentApiIntegrationTest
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

    @Test
    void shouldGetAvailableSlots()
            throws Exception {

        requestAvailability(
                employee.getId(),
                service.getId(),
                appointmentDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.serviceId")
                        .value(service.getId().intValue()))
                .andExpect(jsonPath("$.durationMinutes")
                        .value(30))
                .andExpect(jsonPath("$.availableSlots")
                        .isArray())
                .andExpect(jsonPath("$.availableSlots.length()")
                        .value(31));
    }

    // ==========================================
    // 2. CALISILMAYAN GUN
    // ==========================================

    @Test
    void shouldReturnEmptySlotsForNonWorkingDay()
            throws Exception {

        var hours = workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        employee.getId(),
                        appointmentDate.getDayOfWeek())
                .orElseThrow();

        hours.setWorkingDay(false);

        hours.setStartTime(null);

        hours.setEndTime(null);

        workingHoursRepository.saveAndFlush(hours);

        requestAvailability(
                employee.getId(),
                service.getId(),
                appointmentDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots.length()")
                        .value(0));
    }

    // ==========================================
    // 3. GECMIS TARIH
    // ==========================================

    @Test
    void shouldRejectPastAvailabilityDate()
            throws Exception {

        requestAvailability(
                employee.getId(),
                service.getId(),
                LocalDate.now(ZONE_ID).minusDays(1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("DATE_IN_PAST"));
    }

    // ==========================================
    // 4. PASIF CALISAN
    // ==========================================

    @Test
    void shouldRejectInactiveEmployeeAvailability()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        requestAvailability(
                employee.getId(),
                service.getId(),
                appointmentDate)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("EMPLOYEE_INACTIVE"));
    }

    // ==========================================
    // 5. PASIF HIZMET
    // ==========================================

    @Test
    void shouldRejectInactiveServiceAvailability()
            throws Exception {

        service.setActive(false);

        barberServiceRepository.saveAndFlush(service);

        requestAvailability(
                employee.getId(),
                service.getId(),
                appointmentDate)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("SERVICE_INACTIVE"));
    }

    // ==========================================
    // 6. ATANMAMIS HIZMET
    // ==========================================

    @Test
    void shouldRejectUnassignedService()
            throws Exception {

        BarberService unassignedService =
                createService(shop);

        requestAvailability(
                employee.getId(),
                unassignedService.getId(),
                appointmentDate)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("SERVICE_NOT_ASSIGNED"));
    }

    // ==========================================
    // 7. OLMAYAN CALISAN
    // ==========================================

    @Test
    void shouldRejectUnknownEmployee()
            throws Exception {

        requestAvailability(
                Long.MAX_VALUE,
                service.getId(),
                appointmentDate)
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 8. OLMAYAN HIZMET
    // ==========================================

    @Test
    void shouldRejectUnknownService()
            throws Exception {

        requestAvailability(
                employee.getId(),
                Long.MAX_VALUE,
                appointmentDate)
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 9. IZIN SAATLERINI CIKARMA
    // ==========================================

    @Test
    void shouldExcludeEmployeeLeaveFromAvailableSlots()
            throws Exception {

        createLeave(
                appointmentDate.atTime(12, 0),
                appointmentDate.atTime(13, 0));

        requestAvailability(
                employee.getId(),
                service.getId(),
                appointmentDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots.length()")
                        .value(26));
    }

    // ==========================================
    // 10. DOLU RANDEVU SAATLERINI CIKARMA
    // ==========================================

    @Test
    void shouldExcludeBookedSlots()
            throws Exception {

        createAppointment(
                anotherCustomer,
                employee,
                appointmentStart,
                AppointmentStatus.CONFIRMED);

        requestAvailability(
                employee.getId(),
                service.getId(),
                appointmentDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots.length()")
                        .value(28));
    }

    // ==========================================
    // 11. BASARILI RANDEVU OLUSTURMA
    // ==========================================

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
    }

    // ==========================================
    // 12. FIYAT VE SURE SNAPSHOT KONTROLU
    // ==========================================

    @Test
    void shouldPreserveAppointmentPriceAndDuration()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isCreated());

        Appointment appointment = appointmentRepository
                .findByCustomerIdOrderByStartDateTimeDesc(
                        customer.getId())
                .get(0);

        service.setName("Premium Sac Kesimi");

        service.setPrice(new BigDecimal("500.00"));

        service.setDurationMinutes(60);

        barberServiceRepository.saveAndFlush(service);

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                appointment.getId())
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceName")
                        .value("Sac Kesimi"))
                .andExpect(jsonPath("$.totalPrice")
                        .value(300.0))
                .andExpect(jsonPath("$.durationMinutes")
                        .value(30));

        Appointment unchanged =
                getAppointment(appointment.getId());

        assertEquals(
                0,
                new BigDecimal("300.00")
                        .compareTo(unchanged.getTotalPrice()));

        assertEquals(
                30,
                unchanged.getDurationMinutes());

        assertEquals(
                appointmentStart.plusMinutes(30),
                unchanged.getEndDateTime());
    }

    // ==========================================
    // 13. AYNI SAATE IKINCI RANDEVU
    // ==========================================

    @Test
    void shouldRejectDoubleBooking()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isCreated());

        bookAppointment(
                anotherCustomerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("SLOT_NOT_AVAILABLE"));

        assertEquals(
                1,
                appointmentRepository
                        .findByEmployeeIdOrderByStartDateTimeAsc(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // 14. MUSTERI RANDEVU CAKISMASI
    // ==========================================

    @Test
    void shouldRejectOverlappingCustomerAppointment()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isCreated());

        bookAppointment(
                customerToken,
                secondEmployee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("CUSTOMER_APPOINTMENT_CONFLICT"));

        assertEquals(
                1,
                appointmentRepository
                        .findByCustomerIdOrderByStartDateTimeDesc(
                                customer.getId())
                        .size());
    }

    // ==========================================
    // 15. BIRBIRINI TAKIP EDEN RANDEVULAR
    // ==========================================

    @Test
    void shouldAllowAdjacentAppointments()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isCreated());

        bookAppointment(
                anotherCustomerToken,
                employee.getId(),
                service.getId(),
                appointmentStart.plusMinutes(30))
                .andExpect(status().isCreated());

        assertEquals(
                2,
                appointmentRepository
                        .findByEmployeeIdOrderByStartDateTimeAsc(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // 16. GECMIS TARIHLI RANDEVU
    // ==========================================

    @Test
    void shouldRejectPastAppointment()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                LocalDateTime.now(ZONE_ID).minusDays(1))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 17. CALISMA SAATLERI DISINDA RANDEVU
    // ==========================================

    @Test
    void shouldRejectAppointmentOutsideWorkingHours()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentDate.atTime(18, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("SLOT_NOT_AVAILABLE"));
    }

    // ==========================================
    // 18. IZIN SAATINDE RANDEVU
    // ==========================================

    @Test
    void shouldRejectAppointmentDuringLeave()
            throws Exception {

        createLeave(
                appointmentStart,
                appointmentStart.plusHours(2));

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("SLOT_NOT_AVAILABLE"));

        assertTrue(
                appointmentRepository
                        .findByCustomerIdOrderByStartDateTimeDesc(
                                customer.getId())
                        .isEmpty());
    }

    // ==========================================
    // 19. GECERSIZ CALISAN ID
    // ==========================================

    @Test
    void shouldRejectInvalidEmployeeId()
            throws Exception {

        bookAppointment(
                customerToken,
                -1L,
                service.getId(),
                appointmentStart)
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 20. BOS HIZMET ID
    // ==========================================

    @Test
    void shouldRejectMissingServiceId()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                null,
                appointmentStart)
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 21. BOS RANDEVU TARIHI
    // ==========================================

    @Test
    void shouldRejectMissingAppointmentDate()
            throws Exception {

        bookAppointment(
                customerToken,
                employee.getId(),
                service.getId(),
                null)
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 22. KENDI RANDEVULARINI LISTELEME
    // ==========================================

    @Test
    void shouldListOwnAppointments()
            throws Exception {

        createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.PENDING);

        createAppointment(
                customer,
                employee,
                appointmentStart.plusHours(1),
                AppointmentStatus.CONFIRMED);

        mockMvc.perform(get(APPOINTMENT_URL)
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(2))
                .andExpect(jsonPath("$[*].status")
                        .value(org.hamcrest.Matchers
                                .containsInAnyOrder(
                                        "PENDING",
                                        "CONFIRMED")));
    }

    // ==========================================
    // 23. BASKA MUSTERININ RANDEVULARINI GOREMEME
    // ==========================================

    @Test
    void shouldNotExposeOtherCustomerAppointments()
            throws Exception {

        createAppointment(
                anotherCustomer,
                employee,
                appointmentStart,
                AppointmentStatus.CONFIRMED);

        mockMvc.perform(get(APPOINTMENT_URL)
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(0));
    }

    // ==========================================
    // 24. KENDI RANDEVU DETAYI
    // ==========================================

    @Test
    void shouldGetOwnAppointmentDetails()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.PENDING);

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                appointment.getId())
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(appointment.getId().intValue()))
                .andExpect(jsonPath("$.customerId")
                        .value(customer.getId().intValue()))
                .andExpect(jsonPath("$.employeeName")
                        .value("Mehmet Yilmaz"))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));
    }

    // ==========================================
    // 25. BASKA MUSTERININ RANDEVU DETAYI
    // ==========================================

    @Test
    void shouldPreventViewingAnotherCustomerAppointment()
            throws Exception {

        Appointment appointment = createAppointment(
                anotherCustomer,
                employee,
                appointmentStart,
                AppointmentStatus.CONFIRMED);

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                appointment.getId())
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_NOT_FOUND"));
    }

    // ==========================================
    // 26. OLMAYAN RANDEVU
    // ==========================================

    @Test
    void shouldRejectUnknownAppointment()
            throws Exception {

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 27. BEKLEYEN RANDEVUYU IPTAL ETME
    // ==========================================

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
    }

    // ==========================================
    // 28. ONAYLANMIS RANDEVUYU IPTAL ETME
    // ==========================================

    @Test
    void shouldCancelConfirmedAppointment()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.CONFIRMED);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "Randevuya gelemeyecegim")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        assertEquals(
                AppointmentStatus.CANCELLED,
                getAppointment(appointment.getId())
                        .getStatus());
    }

    // ==========================================
    // 29. IPTAL EDILEN SAATI TEKRAR KULLANMA
    // ==========================================

    @Test
    void shouldAllowBookingCancelledAppointmentSlot()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.CONFIRMED);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "Planlarim degisti")
                .andExpect(status().isOk());

        bookAppointment(
                anotherCustomerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));

        assertEquals(
                AppointmentStatus.CANCELLED,
                getAppointment(appointment.getId())
                        .getStatus());

        assertEquals(
                2,
                appointmentRepository
                        .findByEmployeeIdOrderByStartDateTimeAsc(
                                employee.getId())
                        .size());
    }

    // ==========================================
    // 30. TEKRAR IPTAL ETME
    // ==========================================

    @Test
    void shouldRejectCancellingAlreadyCancelledAppointment()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.CANCELLED);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "Tekrar iptal")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_STATUS_TRANSITION"));
    }

    // ==========================================
    // 31. BOS IPTAL GEREKCESI
    // ==========================================

    @Test
    void shouldRejectBlankCancellationReason()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                appointmentStart,
                AppointmentStatus.PENDING);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "")
                .andExpect(status().isBadRequest());

        assertEquals(
                AppointmentStatus.PENDING,
                getAppointment(appointment.getId())
                        .getStatus());
    }

    // ==========================================
    // 32. BASKA MUSTERININ RANDEVUSUNU IPTAL ETME
    // ==========================================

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
    }

    // ==========================================
    // 33. BASLAMIS RANDEVUYU IPTAL ETME
    // ==========================================

    @Test
    void shouldRejectCancellingStartedAppointment()
            throws Exception {

        Appointment appointment = createAppointment(
                customer,
                employee,
                LocalDateTime.now(ZONE_ID)
                        .minusMinutes(10),
                AppointmentStatus.CONFIRMED);

        cancelAppointment(
                customerToken,
                appointment.getId(),
                "Gec iptal")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_ALREADY_STARTED"));

        assertEquals(
                AppointmentStatus.CONFIRMED,
                getAppointment(appointment.getId())
                        .getStatus());
    }

    // ==========================================
    // 34. BERBER SAHIBI YETKI KONTROLU
    // ==========================================

    @Test
    void shouldPreventOwnerFromAccessingCustomerApi()
            throws Exception {

        bookAppointment(
                ownerToken,
                employee.getId(),
                service.getId(),
                appointmentStart)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403));
    }

    // ==========================================
    // 35. TOKEN OLMADAN RANDEVU OLUSTURMA
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedAppointment()
            throws Exception {

        mockMvc.perform(post(APPOINTMENT_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(appointmentJson(
                        employee.getId(),
                        service.getId(),
                        appointmentStart)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status")
                        .value(401));
    }
}