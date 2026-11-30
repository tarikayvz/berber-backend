package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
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

@Transactional
class AppointmentAutomationRepositoryTest
        extends BaseIntegrationTest {

    private static final LocalDateTime NOW =
            LocalDateTime.of(
                    2030, 1, 15, 14, 0);

    private static final Pageable DEFAULT_PAGE =
            PageRequest.of(0, 100);

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User owner;

    private User customer;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    // ==========================================
    // TEST FIXTURE
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Test Owner",
                "BARBER_OWNER");

        customer = createUser(
                "Test Customer",
                "CUSTOMER");

        shop = new BarberShop();

        shop.setName("Automation Test Barber");
        shop.setCity("Samsun");
        shop.setDistrict("Atakum");
        shop.setAddress("Test Mahallesi No 10");
        shop.setPhone("05551234567");
        shop.setDescription("Automation test shop");
        shop.setOwner(owner);

        shop = barberShopRepository
                .saveAndFlush(shop);

        employee = new Employee();

        employee.setName("Mehmet Yilmaz");
        employee.setPhone("05559876543");
        employee.setSpecialization("Sac kesimi");
        employee.setDescription("Test employee");
        employee.setActive(true);
        employee.setBarberShop(shop);

        employee = employeeRepository
                .saveAndFlush(employee);

        service = new BarberService();

        service.setName("Sac Kesimi");
        service.setDescription("Test service");
        service.setPrice(new BigDecimal("300.00"));
        service.setDurationMinutes(30);
        service.setActive(true);
        service.setBarberShop(shop);

        service = barberServiceRepository
                .saveAndFlush(service);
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
                UUID.randomUUID()
                        + "@example.com");

        user.setPassword(
                passwordEncoder.encode(
                        "GucluSifre123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Appointment createAppointment(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        Appointment appointment =
                new Appointment();

        appointment.setCustomer(customer);
        appointment.setBarberShop(shop);
        appointment.setEmployee(employee);
        appointment.setService(service);

        appointment.setServiceName(
                service.getName());

        appointment.setTotalPrice(
                service.getPrice());

        appointment.setDurationMinutes(
                service.getDurationMinutes());

        appointment.setStartDateTime(
                startDateTime);

        appointment.setEndDateTime(
                startDateTime.plusMinutes(
                        service.getDurationMinutes()));

        appointment.setStatus(status);

        appointment.setCustomerNote(
                "Automation test appointment");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    private List<Long> findExpiredPending() {

        return appointmentRepository
                .findExpiredPendingAppointmentIds(
                        AppointmentStatus.PENDING,
                        NOW,
                        DEFAULT_PAGE);
    }

    private List<Long> findExpiredConfirmed() {

        return appointmentRepository
                .findExpiredConfirmedAppointmentIds(
                        AppointmentStatus.CONFIRMED,
                        NOW,
                        DEFAULT_PAGE);
    }

    private List<Long> findOverdueInProgress() {

        return appointmentRepository
                .findOverdueInProgressAppointmentIds(
                        AppointmentStatus.IN_PROGRESS,
                        NOW,
                        DEFAULT_PAGE);
    }

    private long countOverdue() {

        return appointmentRepository
                .countOverdueAppointments(
                        AppointmentStatus.IN_PROGRESS,
                        NOW);
    }

    // ==========================================
    // 1. EXPIRED PENDING APPOINTMENTS
    // ==========================================

    @Test
    void shouldFindExpiredPendingAppointment() {

        Appointment appointment =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        List<Long> result =
                findExpiredPending();

        assertEquals(1, result.size());

        assertTrue(
                result.contains(
                        appointment.getId()));
    }

    @Test
    void shouldFindPendingAppointmentStartingExactlyNow() {

        Appointment appointment =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW);

        List<Long> result =
                findExpiredPending();

        assertEquals(1, result.size());

        assertTrue(
                result.contains(
                        appointment.getId()));
    }

    @Test
    void shouldNotFindFuturePendingAppointment() {

        createAppointment(
                AppointmentStatus.PENDING,
                NOW.plusMinutes(1));

        List<Long> result =
                findExpiredPending();

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldNotFindOtherStatusesInPendingQuery() {

        for (AppointmentStatus status
                : AppointmentStatus.values()) {

            if (status != AppointmentStatus.PENDING) {

                createAppointment(
                        status,
                        NOW.minusHours(2));
            }
        }

        List<Long> result =
                findExpiredPending();

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindOnlyExpiredPendingAppointments() {

        Appointment expired =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusMinutes(15));

        createAppointment(
                AppointmentStatus.PENDING,
                NOW.plusHours(1));

        createAppointment(
                AppointmentStatus.CANCELLED,
                NOW.minusHours(2));

        List<Long> result =
                findExpiredPending();

        assertEquals(
                List.of(expired.getId()),
                result);
    }

    // ==========================================
    // 2. EXPIRED CONFIRMED APPOINTMENTS
    // ==========================================

    @Test
    void shouldFindExpiredConfirmedAppointment() {

        Appointment appointment =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        List<Long> result =
                findExpiredConfirmed();

        assertEquals(1, result.size());

        assertTrue(
                result.contains(
                        appointment.getId()));
    }

    @Test
    void shouldFindConfirmedAppointmentEndingExactlyNow() {

        Appointment appointment =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusMinutes(30));

        assertEquals(
                NOW,
                appointment.getEndDateTime());

        List<Long> result =
                findExpiredConfirmed();

        assertEquals(
                List.of(appointment.getId()),
                result);
    }

    @Test
    void shouldNotFindConfirmedAppointmentBeforeEndTime() {

        createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.minusMinutes(15));

        List<Long> result =
                findExpiredConfirmed();

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldNotFindOtherStatusesInConfirmedQuery() {

        for (AppointmentStatus status
                : AppointmentStatus.values()) {

            if (status != AppointmentStatus.CONFIRMED) {

                createAppointment(
                        status,
                        NOW.minusHours(2));
            }
        }

        List<Long> result =
                findExpiredConfirmed();

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindOnlyExpiredConfirmedAppointments() {

        Appointment expired =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.plusHours(1));

        createAppointment(
                AppointmentStatus.NO_SHOW,
                NOW.minusHours(2));

        List<Long> result =
                findExpiredConfirmed();

        assertEquals(
                List.of(expired.getId()),
                result);
    }

    // ==========================================
    // 3. OVERDUE IN_PROGRESS APPOINTMENTS
    // ==========================================

    @Test
    void shouldFindOverdueInProgressAppointment() {

        Appointment appointment =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusHours(1));

        List<Long> result =
                findOverdueInProgress();

        assertEquals(
                List.of(appointment.getId()),
                result);
    }

    @Test
    void shouldFindInProgressAppointmentEndingExactlyNow() {

        Appointment appointment =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusMinutes(30));

        List<Long> result =
                findOverdueInProgress();

        assertEquals(
                List.of(appointment.getId()),
                result);
    }

    @Test
    void shouldNotFindInProgressAppointmentBeforeEndTime() {

        createAppointment(
                AppointmentStatus.IN_PROGRESS,
                NOW.minusMinutes(10));

        List<Long> result =
                findOverdueInProgress();

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldNotFindOtherStatusesInOverdueQuery() {

        for (AppointmentStatus status
                : AppointmentStatus.values()) {

            if (status != AppointmentStatus.IN_PROGRESS) {

                createAppointment(
                        status,
                        NOW.minusHours(2));
            }
        }

        List<Long> result =
                findOverdueInProgress();

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // 4. COUNT OVERDUE APPOINTMENTS
    // ==========================================

    @Test
    void shouldReturnZeroWhenNoOverdueAppointmentsExist() {

        assertEquals(
                0L,
                countOverdue());
    }

    @Test
    void shouldCountOnlyOverdueInProgressAppointments() {

        createAppointment(
                AppointmentStatus.IN_PROGRESS,
                NOW.minusHours(3));

        createAppointment(
                AppointmentStatus.IN_PROGRESS,
                NOW.minusHours(2));

        createAppointment(
                AppointmentStatus.IN_PROGRESS,
                NOW.minusMinutes(30));

        createAppointment(
                AppointmentStatus.IN_PROGRESS,
                NOW.minusMinutes(10));

        createAppointment(
                AppointmentStatus.COMPLETED,
                NOW.minusHours(4));

        createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.minusHours(5));

        assertEquals(
                3L,
                countOverdue());
    }

    @Test
    void shouldCountAllOverdueAppointmentsWithoutBatchLimit() {

        for (int i = 0; i < 5; i++) {

            createAppointment(
                    AppointmentStatus.IN_PROGRESS,
                    NOW.minusHours(i + 1));
        }

        List<Long> limitedResult =
                appointmentRepository
                        .findOverdueInProgressAppointmentIds(
                                AppointmentStatus.IN_PROGRESS,
                                NOW,
                                PageRequest.of(0, 2));

        assertEquals(
                2,
                limitedResult.size());

        assertEquals(
                5L,
                countOverdue());
    }

    // ==========================================
    // 5. BATCH SIZE AND ORDERING
    // ==========================================

    @Test
    void shouldRespectPendingAppointmentBatchSize() {

        for (int i = 0; i < 5; i++) {

            createAppointment(
                    AppointmentStatus.PENDING,
                    NOW.minusHours(i + 1));
        }

        List<Long> result =
                appointmentRepository
                        .findExpiredPendingAppointmentIds(
                                AppointmentStatus.PENDING,
                                NOW,
                                PageRequest.of(0, 2));

        assertEquals(
                2,
                result.size());
    }

    @Test
    void shouldOrderPendingAppointmentsByStartTimeAndId() {

        Appointment newest =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        Appointment oldest =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(3));

        Appointment sameTime =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(3));

        List<Long> result =
                findExpiredPending();

        assertEquals(
                List.of(
                        oldest.getId(),
                        sameTime.getId(),
                        newest.getId()),
                result);
    }

    @Test
    void shouldOrderConfirmedAppointmentsAndRespectBatchSize() {

        createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.minusHours(1));

        Appointment oldest =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(4));

        Appointment secondOldest =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(3));

        createAppointment(
                AppointmentStatus.CONFIRMED,
                NOW.minusHours(2));

        List<Long> result =
                appointmentRepository
                        .findExpiredConfirmedAppointmentIds(
                                AppointmentStatus.CONFIRMED,
                                NOW,
                                PageRequest.of(0, 2));

        assertEquals(
                List.of(
                        oldest.getId(),
                        secondOldest.getId()),
                result);
    }
}