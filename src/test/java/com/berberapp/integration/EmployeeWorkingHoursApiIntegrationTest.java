package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class EmployeeWorkingHoursApiIntegrationTest
        extends BaseIntegrationTest {

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String WORKING_HOURS_URL =
            "/api/owner/employees/{employeeId}/working-hours";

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
    private EmployeeWorkingHoursRepository workingHoursRepository;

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

    private EmployeeWorkingHours createWorkingHours(
            Employee employee,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            boolean workingDay) {

        EmployeeWorkingHours workingHours =
                new EmployeeWorkingHours();

        workingHours.setEmployee(employee);

        workingHours.setDayOfWeek(dayOfWeek);

        workingHours.setStartTime(startTime);

        workingHours.setEndTime(endTime);

        workingHours.setWorkingDay(workingDay);

        return workingHoursRepository
                .saveAndFlush(workingHours);
    }

    private Appointment createFutureAppointment() {

        LocalDate date =
                LocalDate.now(ZONE_ID).plusDays(7);

        LocalDateTime startDateTime =
                date.atTime(10, 0);

        createWorkingHours(
                employee,
                date.getDayOfWeek(),
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(shop);

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(service.getName());

        appointment.setTotalPrice(service.getPrice());

        appointment.setDurationMinutes(
                service.getDurationMinutes());

        appointment.setStartDateTime(startDateTime);

        appointment.setEndDateTime(
                startDateTime.plusMinutes(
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

    private String jsonString(String value) {

        return value == null
                ? "null"
                : "\"" + value + "\"";
    }

    private String workingHoursJson(
            String dayOfWeek,
            String startTime,
            String endTime,
            Boolean workingDay) {

        return """
                {
                    "dayOfWeek": %s,
                    "startTime": %s,
                    "endTime": %s,
                    "workingDay": %s
                }
                """.formatted(
                        jsonString(dayOfWeek),
                        jsonString(startTime),
                        jsonString(endTime),
                        workingDay);
    }

    private String weeklyScheduleJson(
            String startTime,
            String endTime) {

        StringBuilder json = new StringBuilder("[");

        for (DayOfWeek day : DayOfWeek.values()) {

            if (json.length() > 1) {

                json.append(",");
            }

            boolean workingDay =
                    day != DayOfWeek.SUNDAY;

            json.append(
                    workingHoursJson(
                            day.name(),
                            workingDay ? startTime : null,
                            workingDay ? endTime : null,
                            workingDay));
        }

        json.append("]");

        return json.toString();
    }

    private EmployeeWorkingHours getWorkingHours(
            DayOfWeek dayOfWeek) {

        return workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        employee.getId(),
                        dayOfWeek)
                .orElseThrow();
    }

    // ==========================================
    // 1. GUNLUK CALISMA SAATI OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateWorkingHours()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "18:00",
                        true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.dayOfWeek")
                        .value("MONDAY"))
                .andExpect(jsonPath("$.workingDay")
                        .value(true));

        EmployeeWorkingHours saved =
                getWorkingHours(DayOfWeek.MONDAY);

        assertEquals(
                LocalTime.of(9, 0),
                saved.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                saved.getEndTime());
    }

    // ==========================================
    // 2. MEVCUT CALISMA SAATINI GUNCELLEME
    // ==========================================

    @Test
    void shouldUpdateExistingWorkingHours()
            throws Exception {

        EmployeeWorkingHours original =
                createWorkingHours(
                        employee,
                        DayOfWeek.MONDAY,
                        LocalTime.of(9, 0),
                        LocalTime.of(18, 0),
                        true);

        Long originalId = original.getId();

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "10:00",
                        "20:00",
                        true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(originalId.intValue()));

        EmployeeWorkingHours updated =
                getWorkingHours(DayOfWeek.MONDAY);

        assertEquals(originalId, updated.getId());

        assertEquals(
                LocalTime.of(10, 0),
                updated.getStartTime());

        assertEquals(
                LocalTime.of(20, 0),
                updated.getEndTime());

        assertEquals(
                1,
                workingHoursRepository
                        .findByEmployeeId(employee.getId())
                        .size());
    }

    // ==========================================
    // 3. CALISILMAYAN GUN OLUSTURMA
    // ==========================================

    @Test
    void shouldSaveNonWorkingDay()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "SUNDAY",
                        null,
                        null,
                        false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayOfWeek")
                        .value("SUNDAY"))
                .andExpect(jsonPath("$.workingDay")
                        .value(false));

        EmployeeWorkingHours saved =
                getWorkingHours(DayOfWeek.SUNDAY);

        assertFalse(saved.isWorkingDay());

        assertNull(saved.getStartTime());

        assertNull(saved.getEndTime());
    }

    // ==========================================
    // 4. HAFTALIK PROGRAM OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateWeeklySchedule()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL + "/weekly",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(weeklyScheduleJson(
                        "09:00",
                        "18:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(7));

        var schedule = workingHoursRepository
                .findByEmployeeId(employee.getId());

        assertEquals(7, schedule.size());

        assertEquals(
                6L,
                schedule.stream()
                        .filter(EmployeeWorkingHours::isWorkingDay)
                        .count());

        assertFalse(
                getWorkingHours(DayOfWeek.SUNDAY)
                        .isWorkingDay());
    }

    // ==========================================
    // 5. HAFTALIK PROGRAM GUNCELLEME
    // ==========================================

    @Test
    void shouldUpdateWeeklySchedule()
            throws Exception {

        for (DayOfWeek day : DayOfWeek.values()) {

            createWorkingHours(
                    employee,
                    day,
                    LocalTime.of(9, 0),
                    LocalTime.of(18, 0),
                    true);
        }

        mockMvc.perform(put(
                WORKING_HOURS_URL + "/weekly",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(weeklyScheduleJson(
                        "10:00",
                        "20:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(7));

        assertEquals(
                7,
                workingHoursRepository
                        .findByEmployeeId(employee.getId())
                        .size());

        for (DayOfWeek day : DayOfWeek.values()) {

            EmployeeWorkingHours hours =
                    getWorkingHours(day);

            if (day == DayOfWeek.SUNDAY) {

                assertFalse(hours.isWorkingDay());

                assertNull(hours.getStartTime());

                assertNull(hours.getEndTime());

            } else {

                assertTrue(hours.isWorkingDay());

                assertEquals(
                        LocalTime.of(10, 0),
                        hours.getStartTime());

                assertEquals(
                        LocalTime.of(20, 0),
                        hours.getEndTime());
            }
        }
    }

    // ==========================================
    // 6. CALISMA SAATLERINI LISTELEME
    // ==========================================

    @Test
    void shouldListWorkingHours()
            throws Exception {

        createWorkingHours(
                employee,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);

        createWorkingHours(
                employee,
                DayOfWeek.TUESDAY,
                LocalTime.of(10, 0),
                LocalTime.of(19, 0),
                true);

        mockMvc.perform(get(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(2))
                .andExpect(jsonPath("$[*].dayOfWeek")
                        .value(org.hamcrest.Matchers
                                .containsInAnyOrder(
                                        "MONDAY",
                                        "TUESDAY")));
    }

    // ==========================================
    // 7. BELIRLI GUNUN CALISMA SAATLERI
    // ==========================================

    @Test
    void shouldGetWorkingHoursByDay()
            throws Exception {

        createWorkingHours(
                employee,
                DayOfWeek.FRIDAY,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);

        mockMvc.perform(get(
                WORKING_HOURS_URL + "/{day}",
                employee.getId(),
                "FRIDAY")
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayOfWeek")
                        .value("FRIDAY"))
                .andExpect(jsonPath("$.workingDay")
                        .value(true));
    }

    // ==========================================
    // 8. KAYDEDILMEMIS GUN
    // ==========================================

    @Test
    void shouldReturnNotFoundForMissingDay()
            throws Exception {

        mockMvc.perform(get(
                WORKING_HOURS_URL + "/{day}",
                employee.getId(),
                "MONDAY")
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("WORKING_HOURS_NOT_FOUND"));
    }

    // ==========================================
    // 9. BASLANGIC BITISTEN SONRA
    // ==========================================

    @Test
    void shouldRejectInvalidTimeRange()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "18:00",
                        "09:00",
                        true)))
                .andExpect(status().isBadRequest());

        assertTrue(
                workingHoursRepository
                        .findByEmployeeId(employee.getId())
                        .isEmpty());
    }

    // ==========================================
    // 10. BASLANGIC VE BITIS ESIT
    // ==========================================

    @Test
    void shouldRejectEqualStartAndEndTime()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "09:00",
                        true)))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 11. BOS BASLANGIC SAATI
    // ==========================================

    @Test
    void shouldRejectMissingStartTime()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        null,
                        "18:00",
                        true)))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 12. BOS BITIS SAATI
    // ==========================================

    @Test
    void shouldRejectMissingEndTime()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        null,
                        true)))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 13. BOS GUN BILGISI
    // ==========================================

    @Test
    void shouldRejectMissingDayOfWeek()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        null,
                        "09:00",
                        "18:00",
                        true)))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 14. BOS WORKING DAY BILGISI
    // ==========================================

    @Test
    void shouldRejectMissingWorkingDay()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "18:00",
                        null)))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 15. EKSIK HAFTALIK PROGRAM
    // ==========================================

    @Test
    void shouldRejectIncompleteWeeklySchedule()
            throws Exception {

        String request = "[" +
                workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "18:00",
                        true)
                + "]";

        mockMvc.perform(put(
                WORKING_HOURS_URL + "/weekly",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        assertTrue(
                workingHoursRepository
                        .findByEmployeeId(employee.getId())
                        .isEmpty());
    }

    // ==========================================
    // 16. TEKRARLANAN HAFTALIK GUN
    // ==========================================

    @Test
    void shouldRejectDuplicateDaysInWeeklySchedule()
            throws Exception {

        String request = weeklyScheduleJson(
                "09:00",
                "18:00")
                .replace(
                        "\"SUNDAY\"",
                        "\"MONDAY\"");

        mockMvc.perform(put(
                WORKING_HOURS_URL + "/weekly",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        assertTrue(
                workingHoursRepository
                        .findByEmployeeId(employee.getId())
                        .isEmpty());
    }

    // ==========================================
    // 17. BASKA ISLETMENIN CALISANINI GUNCELLEME
    // ==========================================

    @Test
    void shouldPreventUpdatingAnotherOwnersWorkingHours()
            throws Exception {

        createWorkingHours(
                anotherEmployee,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "12:00",
                        "13:00",
                        true)))
                .andExpect(status().isNotFound());

        EmployeeWorkingHours unchanged =
                workingHoursRepository
                        .findByEmployeeIdAndDayOfWeek(
                                anotherEmployee.getId(),
                                DayOfWeek.MONDAY)
                        .orElseThrow();

        assertEquals(
                LocalTime.of(9, 0),
                unchanged.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                unchanged.getEndTime());
    }

    // ==========================================
    // 18. BASKA ISLETMENIN SAATLERINI LISTELEME
    // ==========================================

    @Test
    void shouldPreventListingAnotherOwnersWorkingHours()
            throws Exception {

        createWorkingHours(
                anotherEmployee,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                true);

        mockMvc.perform(get(
                WORKING_HOURS_URL,
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 19. OLMAYAN CALISANI GUNCELLEME
    // ==========================================

    @Test
    void shouldRejectUnknownEmployee()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "18:00",
                        true)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 20. RANDEVUSU BULUNAN GUNU KAPATMA
    // ==========================================

    @Test
    void shouldRejectClosingDayWithActiveAppointment()
            throws Exception {

        Appointment appointment =
                createFutureAppointment();

        DayOfWeek day =
                appointment.getStartDateTime()
                        .getDayOfWeek();

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        day.name(),
                        null,
                        null,
                        false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_SCHEDULE_CONFLICT"));

        assertTrue(
                getWorkingHours(day).isWorkingDay());

        Appointment unchanged =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                unchanged.getStatus());
    }

    // ==========================================
    // 21. RANDEVUYLA CAKISAN SAAT DEGISIKLIGI
    // ==========================================

    @Test
    void shouldRejectScheduleConflictingWithAppointment()
            throws Exception {

        Appointment appointment =
                createFutureAppointment();

        DayOfWeek day =
                appointment.getStartDateTime()
                        .getDayOfWeek();

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        day.name(),
                        "12:00",
                        "18:00",
                        true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_SCHEDULE_CONFLICT"));

        EmployeeWorkingHours unchanged =
                getWorkingHours(day);

        assertEquals(
                LocalTime.of(9, 0),
                unchanged.getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                unchanged.getEndTime());
    }

    // ==========================================
    // 22. RANDEVUYLA UYUMLU SAAT DEGISIKLIGI
    // ==========================================

    @Test
    void shouldAllowScheduleCompatibleWithAppointment()
            throws Exception {

        Appointment appointment =
                createFutureAppointment();

        DayOfWeek day =
                appointment.getStartDateTime()
                        .getDayOfWeek();

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        day.name(),
                        "08:00",
                        "20:00",
                        true)))
                .andExpect(status().isOk());

        EmployeeWorkingHours updated =
                getWorkingHours(day);

        assertEquals(
                LocalTime.of(8, 0),
                updated.getStartTime());

        assertEquals(
                LocalTime.of(20, 0),
                updated.getEndTime());

        Appointment unchanged =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                unchanged.getStatus());
    }

    // ==========================================
    // 23. MUSTERI YETKI KONTROLU
    // ==========================================

    @Test
    void shouldPreventCustomerFromUpdatingWorkingHours()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "18:00",
                        true)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403));
    }

    // ==========================================
    // 24. TOKEN OLMADAN CALISMA SAATI DEGISTIRME
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedWorkingHoursUpdate()
            throws Exception {

        mockMvc.perform(put(
                WORKING_HOURS_URL,
                employee.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(workingHoursJson(
                        "MONDAY",
                        "09:00",
                        "18:00",
                        true)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status")
                        .value(401));
    }
}