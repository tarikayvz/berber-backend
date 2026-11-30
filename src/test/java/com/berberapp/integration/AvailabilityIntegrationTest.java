
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.*;
import com.berberapp.repository.*;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.LeaveType;

import com.berberapp.dto.AvailabilityResponse;

import com.berberapp.exception.BadRequestException;

import com.berberapp.service.AvailabilityService;

@Transactional
class AvailabilityIntegrationTest
        extends BaseIntegrationTest {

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
    private EmployeeLeaveRepository leaveRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AvailabilityService availabilityService;

    private User owner;
    private User customer;

    private BarberShop shop;
    private Employee employee;
    private BarberService service;

    private EmployeeServiceAssignment assignment;

    private EmployeeWorkingHours workingHours;

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private LocalDate testDate;

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        testDate = LocalDate.now(ZONE_ID)
            .plusDays(7);

        owner = createUser(
            "Test Owner",
            "availability-owner@test.com",
            "BARBER_OWNER");

        customer = createUser(
            "Test Customer",
            "availability-customer@test.com",
            "CUSTOMER");

        shop = new BarberShop();

        shop.setName("Test Barber");
        shop.setCity("Gumushane");
        shop.setDistrict("Kelkit");
        shop.setAddress("Test Adres");
        shop.setPhone("05551234567");
        shop.setDescription("Test Isletmesi");
        shop.setOwner(owner);

        shop = barberShopRepository.saveAndFlush(shop);

        employee = new Employee();

        employee.setName("Mehmet Yilmaz");
        employee.setPhone("05554443322");
        employee.setSpecialization("Sac Kesimi");
        employee.setActive(true);
        employee.setBarberShop(shop);

        employee =
            employeeRepository.saveAndFlush(employee);

        service = new BarberService();

        service.setName("Sac Kesimi");
        service.setDescription("Test Hizmeti");
        service.setPrice(new BigDecimal("300.00"));
        service.setDurationMinutes(30);
        service.setActive(true);
        service.setBarberShop(shop);

        service =
            barberServiceRepository.saveAndFlush(service);

        assignment = new EmployeeServiceAssignment();

        assignment.setEmployee(employee);
        assignment.setService(service);

        assignment =
            assignmentRepository.saveAndFlush(assignment);

        workingHours = new EmployeeWorkingHours();

        workingHours.setEmployee(employee);

        workingHours.setDayOfWeek(
            testDate.getDayOfWeek());

        workingHours.setStartTime(
            LocalTime.of(9, 0));

        workingHours.setEndTime(
            LocalTime.of(17, 0));

        workingHours.setWorkingDay(true);

        workingHours =
            workingHoursRepository.saveAndFlush(
                workingHours);
    }

    // ==========================================
    // YARDIMCI METOTLAR
    // ==========================================

    private User createUser(
            String name,
            String email,
            String role) {

        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setPassword("test-password");
        user.setPhone("05551112233");
        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private AvailabilityResponse getAvailability() {

        return availabilityService.getAvailableSlots(
            employee.getId(),
            service.getId(),
            testDate);
    }

    private LocalDateTime at(int hour, int minute) {

        return testDate.atTime(hour, minute);
    }

    private boolean hasSlot(int hour, int minute) {

        return getAvailability()
            .getAvailableSlots()
            .stream()
            .anyMatch(slot ->
                slot.getStartDateTime()
                    .equals(at(hour, minute)));
    }

    private void createLeave(
            LocalDateTime start,
            LocalDateTime end,
            LeaveType type) {

        EmployeeLeave leave = new EmployeeLeave();

        leave.setEmployee(employee);
        leave.setLeaveType(type);
        leave.setStartDateTime(start);
        leave.setEndDateTime(end);
        leave.setReason("Test Izni");

        leaveRepository.saveAndFlush(leave);
    }

    private void createAppointment(
            LocalDateTime start,
            AppointmentStatus status) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);
        appointment.setEmployee(employee);
        appointment.setBarberShop(shop);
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

        appointmentRepository.saveAndFlush(appointment);
    }

    // ==========================================
    // TEST 1 - NORMAL CALISMA GUNU
    // ==========================================

    @Test
    void shouldReturnAvailableSlots() {

        AvailabilityResponse result =
            getAvailability();

        assertEquals(
            31,
            result.getAvailableSlots().size());

        assertEquals(
            at(9, 0),
            result.getAvailableSlots()
                .get(0).getStartDateTime());

        assertEquals(
            at(16, 30),
            result.getAvailableSlots()
                .get(30).getStartDateTime());

        assertEquals(
            at(17, 0),
            result.getAvailableSlots()
                .get(30).getEndDateTime());
    }

    // ==========================================
    // TEST 2 - CALISILMAYAN GUN
    // ==========================================

    @Test
    void shouldReturnEmptyOnNonWorkingDay() {

        workingHours.setWorkingDay(false);
        workingHours.setStartTime(null);
        workingHours.setEndTime(null);

        workingHoursRepository.saveAndFlush(
            workingHours);

        assertTrue(
            getAvailability()
                .getAvailableSlots()
                .isEmpty());
    }

    // ==========================================
    // TEST 3 - MESAISI TANIMLANMAMIS GUN
    // ==========================================

    @Test
    void shouldReturnEmptyWithoutWorkingHours() {

        workingHoursRepository.delete(workingHours);
        workingHoursRepository.flush();

        assertTrue(
            getAvailability()
                .getAvailableSlots()
                .isEmpty());
    }

    // ==========================================
    // TEST 4 - TAM GUN IZIN
    // ==========================================

    @Test
    void shouldReturnEmptyOnFullDayLeave() {

        createLeave(
            testDate.atStartOfDay(),
            testDate.plusDays(1).atStartOfDay(),
            LeaveType.ANNUAL_LEAVE);

        assertTrue(
            getAvailability()
                .getAvailableSlots()
                .isEmpty());
    }

    // ==========================================
    // TEST 5 - SAATLIK IZIN
    // ==========================================

    @Test
    void shouldExcludeHourlyLeaveSlots() {

        createLeave(
            at(12, 0),
            at(13, 0),
            LeaveType.HOURLY_LEAVE);

        AvailabilityResponse result =
            getAvailability();

        assertEquals(
            26,
            result.getAvailableSlots().size());

        assertTrue(hasSlot(11, 30));

        assertFalse(hasSlot(11, 45));
        assertFalse(hasSlot(12, 0));
        assertFalse(hasSlot(12, 15));
        assertFalse(hasSlot(12, 30));
        assertFalse(hasSlot(12, 45));

        assertTrue(hasSlot(13, 0));
    }

    // ==========================================
    // TEST 6 - MEVCUT RANDEVU
    // ==========================================

    @Test
    void shouldExcludeBookedSlots() {

        createAppointment(
            at(10, 0),
            AppointmentStatus.CONFIRMED);

        AvailabilityResponse result =
            getAvailability();

        assertEquals(
            28,
            result.getAvailableSlots().size());

        assertTrue(hasSlot(9, 30));

        assertFalse(hasSlot(9, 45));
        assertFalse(hasSlot(10, 0));
        assertFalse(hasSlot(10, 15));

        assertTrue(hasSlot(10, 30));
    }

    // ==========================================
    // TEST 7 - IPTAL EDILEN RANDEVU
    // ==========================================

    @Test
    void shouldIgnoreCancelledAppointments() {

        createAppointment(
            at(10, 0),
            AppointmentStatus.CANCELLED);

        assertEquals(
            31,
            getAvailability()
                .getAvailableSlots().size());

        assertTrue(hasSlot(10, 0));
    }

    // ==========================================
    // TEST 8 - PASIF CALISAN
    // ==========================================

    @Test
    void shouldRejectInactiveEmployee() {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> getAvailability());

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());

        assertEquals(
            "EMPLOYEE_INACTIVE",
            exception.getCode());
    }

    // ==========================================
    // TEST 9 - PASIF HIZMET
    // ==========================================

    @Test
    void shouldRejectInactiveService() {

        service.setActive(false);

        barberServiceRepository.saveAndFlush(service);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> getAvailability());

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());

        assertEquals(
            "SERVICE_INACTIVE",
            exception.getCode());
    }

    // ==========================================
    // TEST 10 - HIZMET ESLESTIRMESI YOK
    // ==========================================

    @Test
    void shouldRejectMissingServiceAssignment() {

        assignmentRepository.delete(assignment);
        assignmentRepository.flush();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> getAvailability());

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());

        assertEquals(
            "SERVICE_NOT_ASSIGNED",
            exception.getCode());
    }

    // ==========================================
    // TEST 11 - GECMIS TARIH
    // ==========================================

    @Test
    void shouldRejectPastDate() {

        LocalDate pastDate =
            LocalDate.now(ZONE_ID).minusDays(1);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> availabilityService
                    .getAvailableSlots(
                        employee.getId(),
                        service.getId(),
                        pastDate));

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());

        assertEquals(
            "DATE_IN_PAST",
            exception.getCode());
    }

    // ==========================================
    // TEST 12 - IZIN VE RANDEVU BIRLIKTE
    // ==========================================

    @Test
    void shouldExcludeLeaveAndAppointmentSlots() {

        createLeave(
            at(12, 0),
            at(13, 0),
            LeaveType.HOURLY_LEAVE);

        createAppointment(
            at(10, 0),
            AppointmentStatus.PENDING);

        AvailabilityResponse result =
            getAvailability();

        assertEquals(
            23,
            result.getAvailableSlots().size());

        assertTrue(hasSlot(9, 0));

        assertFalse(hasSlot(10, 0));
        assertFalse(hasSlot(12, 0));

        assertTrue(hasSlot(13, 0));

        assertTrue(hasSlot(16, 30));
    }
}
