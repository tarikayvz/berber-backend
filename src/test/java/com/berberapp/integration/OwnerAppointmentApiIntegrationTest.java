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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class OwnerAppointmentApiIntegrationTest
        extends BaseIntegrationTest {

    private static final String APPOINTMENT_URL =
            "/api/owner/appointments";

    private static final String PASSWORD =
            "GucluSifre123!";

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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;

    private User anotherOwner;

    private User customer;

    private User anotherCustomer;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private Employee secondEmployee;

    private Employee anotherEmployee;

    private BarberService service;

    private BarberService anotherService;

    private String ownerToken;

    private String customerToken;

    private LocalDate appointmentDate;

    private LocalDateTime futureStart;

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

        anotherCustomer = createUser(
                "Diger Musteri",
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

        secondEmployee = createEmployee(
                shop,
                "Ahmet Kaya");

        anotherEmployee = createEmployee(
                anotherShop,
                "Ali Demir");

        service = createService(
                shop,
                "Sac Kesimi");

        anotherService = createService(
                anotherShop,
                "Sakal Kesimi");

        ownerToken =
                jwtService.generateToken(owner);

        customerToken =
                jwtService.generateToken(customer);

        appointmentDate =
                LocalDate.now(ZONE_ID).plusDays(7);

        futureStart =
                appointmentDate.atTime(10, 0);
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
            BarberShop shop,
            String name) {

        BarberService service = new BarberService();

        service.setName(name);

        service.setDescription("Test hizmeti");

        service.setPrice(new BigDecimal("300.00"));

        service.setDurationMinutes(30);

        service.setActive(true);

        service.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(service);
    }

    private Appointment createAppointment(
            User customer,
            Employee employee,
            BarberService service,
            LocalDateTime start,
            AppointmentStatus status,
            BigDecimal price) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(
                employee.getBarberShop());

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(service.getName());

        appointment.setTotalPrice(price);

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

    private Appointment createOwnAppointment(
            AppointmentStatus status,
            LocalDateTime start) {

        return createAppointment(
                customer,
                employee,
                service,
                start,
                status,
                service.getPrice());
    }

    private Appointment createAnotherShopAppointment() {

        return createAppointment(
                anotherCustomer,
                anotherEmployee,
                anotherService,
                futureStart,
                AppointmentStatus.PENDING,
                anotherService.getPrice());
    }

    private Appointment getAppointment(Long id) {

        return appointmentRepository
                .findById(id)
                .orElseThrow();
    }

    private void assertAppointmentStatus(
            Long appointmentId,
            AppointmentStatus expectedStatus) {

        assertEquals(
                expectedStatus,
                getAppointment(appointmentId)
                        .getStatus());
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String reasonJson(String reason) {

        return """
                {
                    "reason": "%s"
                }
                """.formatted(reason);
    }

    private ResultActions listAppointments(
            Long shopId,
            LocalDate startDate,
            LocalDate endDate,
            Long employeeId,
            AppointmentStatus status)
            throws Exception {

        var request = get(
                APPOINTMENT_URL + "/shop/{shopId}",
                shopId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .param(
                        "startDate",
                        startDate.toString())
                .param(
                        "endDate",
                        endDate.toString());

        if (employeeId != null) {

            request.param(
                    "employeeId",
                    employeeId.toString());
        }

        if (status != null) {

            request.param(
                    "status",
                    status.name());
        }

        return mockMvc.perform(request);
    }

    private ResultActions changeStatus(
            Long appointmentId,
            String action)
            throws Exception {

        return mockMvc.perform(patch(
                APPOINTMENT_URL + "/{id}/" + action,
                appointmentId)
                .header(
                        "Authorization",
                        bearer(ownerToken)));
    }

    private ResultActions changeStatusWithReason(
            Long appointmentId,
            String action,
            String reason)
            throws Exception {

        return mockMvc.perform(patch(
                APPOINTMENT_URL + "/{id}/" + action,
                appointmentId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(reasonJson(reason)));
    }

    private ResultActions getDailySummary(
            Long shopId,
            LocalDate date)
            throws Exception {

        return mockMvc.perform(get(
                APPOINTMENT_URL
                        + "/shop/{shopId}/summary",
                shopId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .param("date", date.toString()));
    }

    // ==========================================
    // 1. ISLETMENIN RANDEVULARINI LISTELEME
    // ==========================================

    @Test
    void shouldListOwnShopAppointments()
            throws Exception {

        createOwnAppointment(
                AppointmentStatus.PENDING,
                futureStart);

        createOwnAppointment(
                AppointmentStatus.CONFIRMED,
                futureStart.plusHours(1));

        createAnotherShopAppointment();

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                null,
                null)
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
    // 2. TARIH ARALIGINA GORE FILTRELEME
    // ==========================================

    @Test
    void shouldFilterAppointmentsByDateRange()
            throws Exception {

        createOwnAppointment(
                AppointmentStatus.PENDING,
                futureStart.minusDays(1));

        Appointment first = createOwnAppointment(
                AppointmentStatus.PENDING,
                appointmentDate.atStartOfDay());

        Appointment second = createOwnAppointment(
                AppointmentStatus.CONFIRMED,
                appointmentDate.atTime(23, 0));

        createOwnAppointment(
                AppointmentStatus.PENDING,
                appointmentDate.plusDays(1)
                        .atStartOfDay());

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                null,
                null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(2))
                .andExpect(jsonPath("$[0].id")
                        .value(first.getId().intValue()))
                .andExpect(jsonPath("$[1].id")
                        .value(second.getId().intValue()));
    }

    // ==========================================
    // 3. CALISANA GORE FILTRELEME
    // ==========================================

    @Test
    void shouldFilterAppointmentsByEmployee()
            throws Exception {

        createOwnAppointment(
                AppointmentStatus.PENDING,
                futureStart);

        createAppointment(
                anotherCustomer,
                secondEmployee,
                service,
                futureStart,
                AppointmentStatus.CONFIRMED,
                service.getPrice());

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                employee.getId(),
                null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(1))
                .andExpect(jsonPath("$[0].employeeId")
                        .value(employee.getId().intValue()));
    }

    // ==========================================
    // 4. DURUMA GORE FILTRELEME
    // ==========================================

    @Test
    void shouldFilterAppointmentsByStatus()
            throws Exception {

        createOwnAppointment(
                AppointmentStatus.PENDING,
                futureStart);

        createOwnAppointment(
                AppointmentStatus.CONFIRMED,
                futureStart.plusHours(1));

        createOwnAppointment(
                AppointmentStatus.CANCELLED,
                futureStart.plusHours(2));

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                null,
                AppointmentStatus.CONFIRMED)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(1))
                .andExpect(jsonPath("$[0].status")
                        .value("CONFIRMED"));
    }

    // ==========================================
    // 5. BIRDEN FAZLA FILTRE
    // ==========================================

    @Test
    void shouldFilterByEmployeeAndStatus()
            throws Exception {

        createOwnAppointment(
                AppointmentStatus.PENDING,
                futureStart);

        Appointment expected =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        futureStart.plusHours(1));

        createAppointment(
                anotherCustomer,
                secondEmployee,
                service,
                futureStart,
                AppointmentStatus.CONFIRMED,
                service.getPrice());

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                employee.getId(),
                AppointmentStatus.CONFIRMED)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(expected.getId().intValue()));
    }

    // ==========================================
    // 6. BOS RANDEVU LISTESI
    // ==========================================

    @Test
    void shouldReturnEmptyAppointmentList()
            throws Exception {

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                null,
                null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(0));
    }

    // ==========================================
    // 7. GECERSIZ TARIH ARALIGI
    // ==========================================

    @Test
    void shouldRejectInvalidDateRange()
            throws Exception {

        listAppointments(
                shop.getId(),
                appointmentDate.plusDays(1),
                appointmentDate,
                null,
                null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400));
    }

    // ==========================================
    // 8. MAKSIMUM TARIH ARALIGI
    // ==========================================

    @Test
    void shouldRejectDateRangeLongerThan31Days()
            throws Exception {

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate.plusDays(32),
                null,
                null)
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 9. BASKA ISLETMENIN RANDEVULARI
    // ==========================================

    @Test
    void shouldPreventListingAnotherOwnersAppointments()
            throws Exception {

        createAnotherShopAppointment();

        listAppointments(
                anotherShop.getId(),
                appointmentDate,
                appointmentDate,
                null,
                null)
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 10. BASKA ISLETMENIN CALISANINI FILTRELEME
    // ==========================================

    @Test
    void shouldRejectEmployeeFromAnotherShop()
            throws Exception {

        listAppointments(
                shop.getId(),
                appointmentDate,
                appointmentDate,
                anotherEmployee.getId(),
                null)
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 11. RANDEVU DETAYI
    // ==========================================

    @Test
    void shouldGetAppointmentDetails()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                appointment.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(appointment.getId().intValue()))
                .andExpect(jsonPath("$.customerName")
                        .value("Test Musteri"))
                .andExpect(jsonPath("$.employeeName")
                        .value("Mehmet Yilmaz"))
                .andExpect(jsonPath("$.serviceName")
                        .value("Sac Kesimi"))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));
    }

    // ==========================================
    // 12. BASKA ISLETMENIN RANDEVU DETAYI
    // ==========================================

    @Test
    void shouldPreventViewingAnotherOwnersAppointment()
            throws Exception {

        Appointment appointment =
                createAnotherShopAppointment();

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                appointment.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_NOT_FOUND"));
    }

    // ==========================================
    // 13. OLMAYAN RANDEVU
    // ==========================================

    @Test
    void shouldRejectUnknownAppointment()
            throws Exception {

        mockMvc.perform(get(
                APPOINTMENT_URL + "/{id}",
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 14. RANDEVU ONAYLAMA
    // ==========================================

    @Test
    void shouldConfirmPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 15. TEKRAR ONAYLAMA
    // ==========================================

    @Test
    void shouldRejectConfirmingConfirmedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        futureStart);

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_STATUS_TRANSITION"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 16. RANDEVU REDDETME
    // ==========================================

    @Test
    void shouldRejectPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "reject",
                "Isletme musait degil")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.cancellationReason")
                        .value("Isletme musait degil"));

        Appointment rejected =
                getAppointment(appointment.getId());

        assertEquals(
                AppointmentStatus.REJECTED,
                rejected.getStatus());

        assertEquals(
                "Isletme musait degil",
                rejected.getCancellationReason());
    }

    // ==========================================
    // 17. BOS RET GEREKCESI
    // ==========================================

    @Test
    void shouldRejectBlankRejectionReason()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "reject",
                "")
                .andExpect(status().isBadRequest());

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
    }

    // ==========================================
    // 18. BEKLEYEN RANDEVUYU IPTAL ETME
    // ==========================================

    @Test
    void shouldCancelPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "Isletme kapali olacak")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason")
                        .value("Isletme kapali olacak"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CANCELLED);
    }

    // ==========================================
    // 19. ONAYLANMIS RANDEVUYU IPTAL ETME
    // ==========================================

    @Test
    void shouldCancelConfirmedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "Calisan musait degil")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CANCELLED);
    }

    // ==========================================
    // 20. BOS IPTAL GEREKCESI
    // ==========================================

    @Test
    void shouldRejectBlankCancellationReason()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "")
                .andExpect(status().isBadRequest());

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 21. IPTAL EDILMIS RANDEVUYU ONAYLAMA
    // ==========================================

    @Test
    void shouldRejectConfirmingCancelledAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CANCELLED,
                        futureStart);

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_STATUS_TRANSITION"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CANCELLED);
    }

    // ==========================================
    // 22. RANDEVUYU BASLATMA
    // ==========================================

    @Test
    void shouldStartConfirmedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(5));

        changeStatus(
                appointment.getId(),
                "start")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("IN_PROGRESS"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.IN_PROGRESS);
    }

    // ==========================================
    // 23. ERKEN RANDEVU BASLATMA
    // ==========================================

    @Test
    void shouldRejectStartingAppointmentTooEarly()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        futureStart);

        changeStatus(
                appointment.getId(),
                "start")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_NOT_STARTED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 24. BEKLEYEN RANDEVUYU BASLATMA
    // ==========================================

    @Test
    void shouldRejectStartingPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(5));

        changeStatus(
                appointment.getId(),
                "start")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_STATUS_TRANSITION"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
    }

    // ==========================================
    // 25. SURESI GECMIS RANDEVUYU BASLATMA
    // ==========================================

    @Test
    void shouldRejectStartingExpiredAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusHours(2));

        changeStatus(
                appointment.getId(),
                "start")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_TIME_EXPIRED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 26. RANDEVUYU TAMAMLAMA
    // ==========================================

    @Test
    void shouldCompleteInProgressAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(20));

        changeStatus(
                appointment.getId(),
                "complete")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("COMPLETED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.COMPLETED);
    }

    // ==========================================
    // 27. ONAYLANMIS RANDEVUYU TAMAMLAMA
    // ==========================================

    @Test
    void shouldRejectCompletingConfirmedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(10));

        changeStatus(
                appointment.getId(),
                "complete")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_STATUS_TRANSITION"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 28. TAMAMLANMIS RANDEVUYU IPTAL ETME
    // ==========================================

    @Test
    void shouldRejectCancellingCompletedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.COMPLETED,
                        LocalDateTime.now(ZONE_ID)
                                .minusHours(2));

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "Gecersiz iptal")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_STATUS_TRANSITION"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.COMPLETED);
    }

    // ==========================================
    // 29. GELMEYEN MUSTERI
    // ==========================================

    @Test
    void shouldMarkAppointmentAsNoShow()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusHours(2));

        changeStatus(
                appointment.getId(),
                "no-show")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("NO_SHOW"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.NO_SHOW);
    }

    // ==========================================
    // 30. ERKEN NO SHOW ISLEMI
    // ==========================================

    @Test
    void shouldRejectMarkingNoShowTooEarly()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(5));

        changeStatus(
                appointment.getId(),
                "no-show")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_NOT_ENDED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 31. BASLAMIS RANDEVUYU ONAYLAMA
    // ==========================================

    @Test
    void shouldRejectConfirmingStartedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(5));

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_ALREADY_STARTED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
    }

    // ==========================================
    // 32. BASLAMIS RANDEVUYU IPTAL ETME
    // ==========================================

    @Test
    void shouldRejectCancellingStartedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(5));

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "Gec iptal")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_ALREADY_STARTED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // 33. BASKA ISLETMENIN RANDEVUSUNU ONAYLAMA
    // ==========================================

    @Test
    void shouldPreventConfirmingAnotherOwnersAppointment()
            throws Exception {

        Appointment appointment =
                createAnotherShopAppointment();

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isNotFound());

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
    }

    // ==========================================
    // 34. BASKA ISLETMENIN RANDEVUSUNU IPTAL ETME
    // ==========================================

    @Test
    void shouldPreventCancellingAnotherOwnersAppointment()
            throws Exception {

        Appointment appointment =
                createAnotherShopAppointment();

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "Yetkisiz iptal")
                .andExpect(status().isNotFound());

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
    }

    // ==========================================
    // 35. GUNLUK RANDEVU OZETI
    // ==========================================

    @Test
    void shouldReturnDailyAppointmentSummary()
            throws Exception {

        LocalDate summaryDate =
                LocalDate.now(ZONE_ID).minusDays(1);

        LocalDateTime start =
                summaryDate.atTime(9, 0);

        AppointmentStatus[] statuses =
                AppointmentStatus.values();

        for (int i = 0; i < statuses.length; i++) {

            createOwnAppointment(
                    statuses[i],
                    start.plusHours(i));
        }

        createAppointment(
                anotherCustomer,
                anotherEmployee,
                anotherService,
                start,
                AppointmentStatus.COMPLETED,
                anotherService.getPrice());

        createOwnAppointment(
                AppointmentStatus.COMPLETED,
                start.minusDays(1));

        getDailySummary(
                shop.getId(),
                summaryDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopId")
                        .value(shop.getId().intValue()))
                .andExpect(jsonPath("$.totalAppointments")
                        .value(7))
                .andExpect(jsonPath("$.pendingAppointments")
                        .value(1))
                .andExpect(jsonPath("$.confirmedAppointments")
                        .value(1))
                .andExpect(jsonPath("$.inProgressAppointments")
                        .value(1))
                .andExpect(jsonPath("$.completedAppointments")
                        .value(1))
                .andExpect(jsonPath("$.cancelledAppointments")
                        .value(1))
                .andExpect(jsonPath("$.rejectedAppointments")
                        .value(1))
                .andExpect(jsonPath("$.noShowAppointments")
                        .value(1));
    }

    // ==========================================
    // 36. GUNLUK GELIR HESAPLAMA
    // ==========================================

    @Test
    void shouldCalculateDailyRevenue()
            throws Exception {

        LocalDate summaryDate =
                LocalDate.now(ZONE_ID).minusDays(1);

        LocalDateTime start =
                summaryDate.atTime(9, 0);

        createAppointment(
                customer,
                employee,
                service,
                start,
                AppointmentStatus.PENDING,
                new BigDecimal("300.00"));

        createAppointment(
                customer,
                employee,
                service,
                start.plusHours(1),
                AppointmentStatus.CONFIRMED,
                new BigDecimal("400.00"));

        createAppointment(
                customer,
                employee,
                service,
                start.plusHours(2),
                AppointmentStatus.IN_PROGRESS,
                new BigDecimal("500.00"));

        createAppointment(
                customer,
                employee,
                service,
                start.plusHours(3),
                AppointmentStatus.COMPLETED,
                new BigDecimal("600.00"));

        createAppointment(
                customer,
                employee,
                service,
                start.plusHours(4),
                AppointmentStatus.CANCELLED,
                new BigDecimal("700.00"));

        createAppointment(
                customer,
                employee,
                service,
                start.plusHours(5),
                AppointmentStatus.REJECTED,
                new BigDecimal("800.00"));

        createAppointment(
                customer,
                employee,
                service,
                start.plusHours(6),
                AppointmentStatus.NO_SHOW,
                new BigDecimal("900.00"));

        // Baska isletmenin geliri dahil edilmemeli.

        createAppointment(
                anotherCustomer,
                anotherEmployee,
                anotherService,
                start,
                AppointmentStatus.COMPLETED,
                new BigDecimal("1000.00"));

        // Hizmetin yeni fiyati eski randevulari
        // etkilememeli.

        service.setPrice(new BigDecimal("1500.00"));

        barberServiceRepository.saveAndFlush(service);

        getDailySummary(
                shop.getId(),
                summaryDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(7))
                .andExpect(jsonPath("$.expectedRevenue")
                        .value(1800.0))
                .andExpect(jsonPath("$.completedRevenue")
                        .value(600.0));
    }

    // ==========================================
    // 37. RANDEVUSUZ GUNUN OZETI
    // ==========================================

    @Test
    void shouldReturnEmptyDailySummary()
            throws Exception {

        getDailySummary(
                shop.getId(),
                appointmentDate)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAppointments")
                        .value(0))
                .andExpect(jsonPath("$.pendingAppointments")
                        .value(0))
                .andExpect(jsonPath("$.confirmedAppointments")
                        .value(0))
                .andExpect(jsonPath("$.completedAppointments")
                        .value(0))
                .andExpect(jsonPath("$.expectedRevenue")
                        .value(0))
                .andExpect(jsonPath("$.completedRevenue")
                        .value(0));
    }

    // ==========================================
    // 38. BASKA ISLETMENIN GUNLUK OZETI
    // ==========================================

    @Test
    void shouldPreventViewingAnotherOwnersSummary()
            throws Exception {

        createAnotherShopAppointment();

        getDailySummary(
                anotherShop.getId(),
                appointmentDate)
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 39. MUSTERI YETKI KONTROLU
    // ==========================================

    @Test
    void shouldPreventCustomerFromAccessingOwnerAppointments()
            throws Exception {

        mockMvc.perform(get(
                APPOINTMENT_URL + "/shop/{shopId}",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(customerToken))
                .param(
                        "startDate",
                        appointmentDate.toString())
                .param(
                        "endDate",
                        appointmentDate.toString()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403));
    }

    // ==========================================
    // 40. TOKEN OLMADAN RANDEVU YONETIMI
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedAppointmentManagement()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        mockMvc.perform(patch(
                APPOINTMENT_URL + "/{id}/confirm",
                appointment.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status")
                        .value(401));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
    }
}