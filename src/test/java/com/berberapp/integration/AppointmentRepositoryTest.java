
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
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

@Transactional
class AppointmentRepositoryTest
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
    private AppointmentRepository appointmentRepository;

    private User owner;
    private User customer;
    private User otherCustomer;

    private BarberShop shop;

    private Employee employee;
    private Employee otherEmployee;

    private BarberService service;

    private static final LocalDateTime START =
        LocalDateTime.of(2030, 1, 10, 10, 0);

    private static final LocalDateTime END =
        START.plusMinutes(30);

    private static final List<AppointmentStatus>
        BLOCKING_STATUSES =
            List.copyOf(
                AppointmentStatus.blockingStatuses());

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
            "Test Owner",
            "owner@test.com",
            "BARBER_OWNER");

        customer = createUser(
            "Test Customer",
            "customer@test.com",
            "CUSTOMER");

        otherCustomer = createUser(
            "Other Customer",
            "othercustomer@test.com",
            "CUSTOMER");

        shop = new BarberShop();

        shop.setName("Test Barber");
        shop.setCity("Gumushane");
        shop.setDistrict("Kelkit");
        shop.setAddress("Test Adres");
        shop.setPhone("05551112233");
        shop.setDescription("Test Isletmesi");
        shop.setOwner(owner);

        shop = barberShopRepository.saveAndFlush(shop);

        employee = createEmployee("Mehmet Yilmaz");

        otherEmployee = createEmployee("Ali Demir");

        service = new BarberService();

        service.setName("Sac Kesimi");
        service.setDescription("Test Hizmeti");
        service.setPrice(new BigDecimal("300.00"));
        service.setDurationMinutes(30);
        service.setActive(true);
        service.setBarberShop(shop);

        service =
            barberServiceRepository.saveAndFlush(service);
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
        user.setPhone("05551234567");
        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Employee createEmployee(String name) {

        Employee emp = new Employee();

        emp.setName(name);
        emp.setPhone("05554443322");
        emp.setSpecialization("Sac Kesimi");
        emp.setDescription("Test Calisani");
        emp.setActive(true);
        emp.setBarberShop(shop);

        return employeeRepository.saveAndFlush(emp);
    }

    private Appointment createAppointment(
            User appointmentCustomer,
            Employee appointmentEmployee,
            LocalDateTime start,
            LocalDateTime end,
            AppointmentStatus status) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(appointmentCustomer);
        appointment.setEmployee(appointmentEmployee);
        appointment.setBarberShop(shop);
        appointment.setService(service);

        appointment.setServiceName(service.getName());
        appointment.setTotalPrice(service.getPrice());
        appointment.setDurationMinutes(
            service.getDurationMinutes());

        appointment.setStartDateTime(start);
        appointment.setEndDateTime(end);
        appointment.setStatus(status);

        appointment.setCustomerNote("Test Randevusu");

        return appointmentRepository
            .saveAndFlush(appointment);
    }

    private List<Appointment> findConflicts(
            Long employeeId,
            LocalDateTime start,
            LocalDateTime end) {

        return appointmentRepository
            .findOverlappingAppointments(
                employeeId,
                start,
                end,
                BLOCKING_STATUSES);
    }

    // ==========================================
    // TEST 1 - RANDEVU KAYDETME
    // ==========================================

    @Test
    void shouldSaveAppointment() {

        Appointment appointment = createAppointment(
            customer,
            employee,
            START,
            END,
            AppointmentStatus.PENDING);

        assertNotNull(appointment.getId());

        assertEquals(
            AppointmentStatus.PENDING,
            appointment.getStatus());

        assertEquals(
            customer.getId(),
            appointment.getCustomer().getId());

        assertEquals(
            employee.getId(),
            appointment.getEmployee().getId());
    }

    // ==========================================
    // TEST 2 - AYNI SAATTE CAKISMA
    // ==========================================

    @Test
    void shouldDetectExactOverlap() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START,
            END);

        assertEquals(1, result.size());
    }

    // ==========================================
    // TEST 3 - BASLANGICTAN CAKISMA
    // ==========================================

    @Test
    void shouldDetectStartOverlap() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START.minusMinutes(15),
            START.plusMinutes(15));

        assertEquals(1, result.size());
    }

    // ==========================================
    // TEST 4 - BITISTEN CAKISMA
    // ==========================================

    @Test
    void shouldDetectEndOverlap() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START.plusMinutes(15),
            END.plusMinutes(15));

        assertEquals(1, result.size());
    }

    // ==========================================
    // TEST 5 - TAMAMEN KAPSAYAN RANDEVU
    // ==========================================

    @Test
    void shouldDetectContainingOverlap() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START.minusMinutes(30),
            END.plusMinutes(30));

        assertEquals(1, result.size());
    }

    // ==========================================
    // TEST 6 - BITIS SAATINDE YENI RANDEVU
    // ==========================================

    @Test
    void shouldAllowAppointmentAfterEnd() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            employee.getId(),
            END,
            END.plusMinutes(30));

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 7 - BASLANGICTAN ONCE BITEN RANDEVU
    // ==========================================

    @Test
    void shouldAllowAppointmentBeforeStart() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START.minusMinutes(30),
            START);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 8 - IPTAL EDILMIS RANDEVU
    // ==========================================

    @Test
    void shouldIgnoreCancelledAppointment() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.CANCELLED);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START,
            END);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 9 - REDDEDILMIS RANDEVU
    // ==========================================

    @Test
    void shouldIgnoreRejectedAppointment() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.REJECTED);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START,
            END);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 10 - ONAYLANMIS RANDEVU
    // ==========================================

    @Test
    void shouldDetectConfirmedAppointment() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.CONFIRMED);

        List<Appointment> result = findConflicts(
            employee.getId(),
            START,
            END);

        assertEquals(1, result.size());
    }

    // ==========================================
    // TEST 11 - FARKLI CALISAN
    // ==========================================

    @Test
    void shouldAllowDifferentEmployee() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result = findConflicts(
            otherEmployee.getId(),
            START,
            END);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 12 - MUSTERI CAKISMASI
    // ==========================================

    @Test
    void shouldDetectCustomerOverlap() {

        createAppointment(
            customer, otherEmployee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result =
            appointmentRepository
                .findOverlappingCustomerAppointments(
                    customer.getId(),
                    START,
                    END,
                    BLOCKING_STATUSES);

        assertEquals(1, result.size());
    }

    // ==========================================
    // TEST 13 - FARKLI MUSTERI
    // ==========================================

    @Test
    void shouldNotDetectDifferentCustomerOverlap() {

        createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        List<Appointment> result =
            appointmentRepository
                .findOverlappingCustomerAppointments(
                    otherCustomer.getId(),
                    START,
                    END,
                    BLOCKING_STATUSES);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TEST 14 - ISLETME SAHIBI KONTROLU
    // ==========================================

    @Test
    void shouldFindAppointmentByOwner() {

        Appointment appointment = createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        Optional<Appointment> result =
            appointmentRepository
                .findByIdAndBarberShopOwnerId(
                    appointment.getId(),
                    owner.getId());

        assertTrue(result.isPresent());

        User otherOwner = createUser(
            "Other Owner",
            "otherowner@test.com",
            "BARBER_OWNER");

        Optional<Appointment> unauthorized =
            appointmentRepository
                .findByIdAndBarberShopOwnerId(
                    appointment.getId(),
                    otherOwner.getId());

        assertTrue(unauthorized.isEmpty());
    }

    // ==========================================
    // TEST 15 - RANDEVU KILITLEME
    // ==========================================

    @Test
    void shouldFindAppointmentForUpdate() {

        Appointment appointment = createAppointment(
            customer, employee,
            START, END,
            AppointmentStatus.PENDING);

        Optional<Appointment> result =
            appointmentRepository.findByIdForUpdate(
                appointment.getId());

        assertTrue(result.isPresent());

        assertEquals(
            appointment.getId(),
            result.get().getId());
    }
}
