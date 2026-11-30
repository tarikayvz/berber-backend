package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import java.util.List;
import java.util.UUID;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.berberapp.entity.*;
import com.berberapp.repository.*;

import com.berberapp.dto.AppointmentRequest;
import com.berberapp.dto.EmployeeLeaveRequest;

import com.berberapp.enums.LeaveType;
import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BusinessException;

import com.berberapp.service.AppointmentService;
import com.berberapp.service.EmployeeLeaveService;

class AppointmentLeaveConcurrencyTest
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
    private AppointmentService appointmentService;

    @Autowired
    private EmployeeLeaveService employeeLeaveService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User owner;
    private User customer;

    private BarberShop shop;
    private Employee employee;
    private BarberService service;

    private LocalDate testDate;

    private ExecutorService executor;

    private boolean setupCompleted;

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final List<AppointmentStatus>
        BLOCKING_STATUSES =
            List.copyOf(
                AppointmentStatus.blockingStatuses());

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        executor = Executors.newFixedThreadPool(2);

        testDate = LocalDate.now(ZONE_ID)
            .plusDays(7);

        String unique = UUID.randomUUID().toString();

        transactionTemplate.executeWithoutResult(status -> {

            owner = createUser(
                "Test Owner",
                "owner-" + unique + "@test.com",
                "BARBER_OWNER");

            customer = createUser(
                "Test Customer",
                "customer-" + unique + "@test.com",
                "CUSTOMER");

            shop = new BarberShop();

            shop.setName("Concurrency Leave Barber");
            shop.setCity("Gumushane");
            shop.setDistrict("Kelkit");
            shop.setAddress("Test Adres");
            shop.setPhone("05551234567");
            shop.setOwner(owner);

            shop = barberShopRepository
                .saveAndFlush(shop);

            employee = new Employee();

            employee.setName("Mehmet Yilmaz");
            employee.setPhone("05554443322");
            employee.setSpecialization("Sac Kesimi");
            employee.setActive(true);
            employee.setBarberShop(shop);

            employee = employeeRepository
                .saveAndFlush(employee);

            service = new BarberService();

            service.setName("Sac Kesimi");
            service.setDescription("Test Hizmeti");
            service.setPrice(new BigDecimal("300.00"));
            service.setDurationMinutes(30);
            service.setActive(true);
            service.setBarberShop(shop);

            service = barberServiceRepository
                .saveAndFlush(service);

            EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

            assignment.setEmployee(employee);
            assignment.setService(service);

            assignmentRepository
                .saveAndFlush(assignment);

            EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

            hours.setEmployee(employee);

            hours.setDayOfWeek(
                testDate.getDayOfWeek());

            hours.setStartTime(
                LocalTime.of(9, 0));

            hours.setEndTime(
                LocalTime.of(17, 0));

            hours.setWorkingDay(true);

            workingHoursRepository
                .saveAndFlush(hours);
        });

        setupCompleted = true;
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

    private LocalDateTime at(
            int hour, int minute) {

        return testDate.atTime(hour, minute);
    }

    private AppointmentRequest createAppointmentRequest(
            LocalDateTime start) {

        AppointmentRequest request =
            new AppointmentRequest();

        request.setEmployeeId(employee.getId());
        request.setServiceId(service.getId());
        request.setStartDateTime(start);
        request.setCustomerNote("Concurrency Test");

        return request;
    }

    private EmployeeLeaveRequest createLeaveRequest(
            LocalDateTime start,
            LocalDateTime end) {

        EmployeeLeaveRequest request =
            new EmployeeLeaveRequest();

        request.setLeaveType(
            LeaveType.HOURLY_LEAVE);

        request.setStartDateTime(start);
        request.setEndDateTime(end);
        request.setReason("Test Izni");

        return request;
    }

    // ==========================================
    // ISLEM SONUCU
    // ==========================================

    private record OperationResult(
        String operation,
        int statusCode
    ) {}

    // ==========================================
    // RANDEVU OLUSTUR
    // ==========================================

    private OperationResult bookAppointment(
            LocalDateTime start) {

        try {

            appointmentService.createAppointment(
                createAppointmentRequest(start),
                customer.getEmail());

            return new OperationResult(
                "APPOINTMENT", 201);

        } catch (BusinessException exception) {

            return new OperationResult(
                "APPOINTMENT",
                exception.getStatus().value());

        } catch (ResponseStatusException exception) {

            return new OperationResult(
                "APPOINTMENT",
                exception.getStatusCode().value());
        }
    }

    // ==========================================
    // IZIN OLUSTUR
    // ==========================================

    private OperationResult createLeave(
            LocalDateTime start,
            LocalDateTime end) {

        try {

            employeeLeaveService.createLeave(
                employee.getId(),
                createLeaveRequest(start, end),
                owner.getEmail());

            return new OperationResult(
                "LEAVE", 201);

        } catch (BusinessException exception) {

            return new OperationResult(
                "LEAVE",
                exception.getStatus().value());

        } catch (ResponseStatusException exception) {

            return new OperationResult(
                "LEAVE",
                exception.getStatusCode().value());
        }
    }

    // ==========================================
    // THREAD BASLANGIC KONTROLU
    // ==========================================

    private Callable<OperationResult> synchronizedTask(
            Callable<OperationResult> operation,
            CountDownLatch readyLatch,
            CountDownLatch startLatch) {

        return () -> {

            readyLatch.countDown();

            if (!startLatch.await(
                    10, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                    "Start latch timeout");
            }

            return operation.call();
        };
    }

    // ==========================================
    // IKI ISLEMI ES ZAMANLI CALISTIR
    // ==========================================

    private List<OperationResult> runConcurrentOperations(
            Callable<OperationResult> operation1,
            Callable<OperationResult> operation2)
            throws Exception {

        CountDownLatch readyLatch =
            new CountDownLatch(2);

        CountDownLatch startLatch =
            new CountDownLatch(1);

        Future<OperationResult> future1 =
            executor.submit(
                synchronizedTask(
                    operation1,
                    readyLatch,
                    startLatch));

        Future<OperationResult> future2 =
            executor.submit(
                synchronizedTask(
                    operation2,
                    readyLatch,
                    startLatch));

        try {

            assertTrue(
                readyLatch.await(
                    10, TimeUnit.SECONDS),
                "Thread'ler hazir olmadi");

        } finally {

            startLatch.countDown();
        }

        OperationResult result1 =
            future1.get(30, TimeUnit.SECONDS);

        OperationResult result2 =
            future2.get(30, TimeUnit.SECONDS);

        System.out.println(
            "Operation 1: " + result1);

        System.out.println(
            "Operation 2: " + result2);

        return List.of(result1, result2);
    }

    // ==========================================
    // SONUC KONTROLLERI
    // ==========================================

    private void assertResults(
            List<OperationResult> results,
            long expectedSuccess,
            long expectedConflict) {

        long successCount = results.stream()
            .filter(r -> r.statusCode() == 201)
            .count();

        long conflictCount = results.stream()
            .filter(r -> r.statusCode() == 409)
            .count();

        assertEquals(
            expectedSuccess,
            successCount,
            results.toString());

        assertEquals(
            expectedConflict,
            conflictCount,
            results.toString());
    }

    private int appointmentCount() {

        return appointmentRepository
            .findByEmployeeIdOrderByStartDateTimeAsc(
                employee.getId())
            .size();
    }

    private int leaveCount() {

        return leaveRepository
            .findByEmployeeId(employee.getId())
            .size();
    }

    // Veritabaninda randevu-izin cakismasi var mi?

    private void assertNoAppointmentLeaveOverlap() {

        List<EmployeeLeave> leaves =
            leaveRepository.findByEmployeeId(
                employee.getId());

        for (EmployeeLeave leave : leaves) {

            List<Appointment> conflicts =
                appointmentRepository
                    .findOverlappingAppointments(
                        employee.getId(),
                        leave.getStartDateTime(),
                        leave.getEndDateTime(),
                        BLOCKING_STATUSES);

            assertTrue(
                conflicts.isEmpty(),
                "Randevu ve izin cakismasi bulundu!");
        }
    }

    // ==========================================
    // TEST 1
    // RANDEVU VE IZIN AYNI ANDA
    // ==========================================

    @Test
    void shouldPreventConcurrentAppointmentAndLeave()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(

                () -> bookAppointment(at(12, 0)),

                () -> createLeave(
                    at(12, 0),
                    at(13, 0))
            );

        assertResults(results, 1, 1);

        assertEquals(
            1,
            appointmentCount() + leaveCount());

        assertNoAppointmentLeaveOverlap();
    }

    // ==========================================
    // TEST 2
    // RANDEVU VARSA IZIN REDDEDILMELI
    // ==========================================

    @Test
    void shouldRejectLeaveWhenAppointmentExists() {

        OperationResult booking =
            bookAppointment(at(12, 0));

        assertEquals(201, booking.statusCode());

        OperationResult leave =
            createLeave(
                at(12, 0),
                at(13, 0));

        assertEquals(409, leave.statusCode());

        assertEquals(1, appointmentCount());

        assertEquals(0, leaveCount());

        assertNoAppointmentLeaveOverlap();
    }

    // ==========================================
    // TEST 3
    // IZIN VARSA RANDEVU REDDEDILMELI
    // ==========================================

    @Test
    void shouldRejectAppointmentWhenLeaveExists() {

        OperationResult leave =
            createLeave(
                at(12, 0),
                at(13, 0));

        assertEquals(201, leave.statusCode());

        OperationResult booking =
            bookAppointment(at(12, 0));

        assertEquals(409, booking.statusCode());

        assertEquals(0, appointmentCount());

        assertEquals(1, leaveCount());

        assertNoAppointmentLeaveOverlap();
    }

    // ==========================================
    // TEST 4
    // FARKLI SAATLERDE RANDEVU VE IZIN
    // ==========================================

    @Test
    void shouldAllowNonOverlappingAppointmentAndLeave()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(

                () -> bookAppointment(at(10, 0)),

                () -> createLeave(
                    at(12, 0),
                    at(13, 0))
            );

        assertResults(results, 2, 0);

        assertEquals(1, appointmentCount());

        assertEquals(1, leaveCount());

        assertNoAppointmentLeaveOverlap();
    }

    // ==========================================
    // TEST 5
    // IKI CAKISAN IZIN AYNI ANDA
    // ==========================================

    @Test
    void shouldPreventConcurrentOverlappingLeaves()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(

                () -> createLeave(
                    at(12, 0),
                    at(13, 0)),

                () -> createLeave(
                    at(12, 30),
                    at(14, 0))
            );

        assertResults(results, 1, 1);

        assertEquals(1, leaveCount());

        assertEquals(0, appointmentCount());
    }

    // ==========================================
    // TEST SONRASI TEMIZLIK
    // ==========================================

    @AfterEach
    void tearDown() throws InterruptedException {

        // 1. THREAD'LERI SONLANDIR

        if (executor != null) {

            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(
                    30, TimeUnit.SECONDS),
                "Thread'ler sonlandirilamadi");
        }

        if (!setupCompleted) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            // ======================================
            // 2. BILDIRIMLERI SIL
            // YENI EKLENEN KISIM
            // ======================================

            for (User user : List.of(owner, customer)) {

                jdbcTemplate.update(
                    """
                    DELETE FROM notifications
                    WHERE recipient_id = ?
                    """,
                    user.getId());
            }

            // ======================================
            // 3. RANDEVULARI SIL
            // ======================================

            appointmentRepository.deleteAll(
                appointmentRepository
                    .findByEmployeeIdOrderByStartDateTimeAsc(
                        employee.getId()));

            appointmentRepository.flush();

            // ======================================
            // 4. CALISAN IZINLERINI SIL
            // ======================================

            leaveRepository.deleteAll(
                leaveRepository.findByEmployeeId(
                    employee.getId()));

            leaveRepository.flush();

            // ======================================
            // 5. HIZMET ATAMALARINI SIL
            // ======================================

            assignmentRepository.deleteAll(
                assignmentRepository.findByEmployeeId(
                    employee.getId()));

            assignmentRepository.flush();

            // ======================================
            // 6. CALISMA SAATLERINI SIL
            // ======================================

            workingHoursRepository.deleteAll(
                workingHoursRepository.findByEmployeeId(
                    employee.getId()));

            workingHoursRepository.flush();

            // ======================================
            // 7. CALISANI SIL
            // ======================================

            employeeRepository.delete(employee);
            employeeRepository.flush();

            // ======================================
            // 8. HIZMETI SIL
            // ======================================

            barberServiceRepository.delete(service);
            barberServiceRepository.flush();

            // ======================================
            // 9. ISLETMEYI SIL
            // ======================================

            barberShopRepository.delete(shop);
            barberShopRepository.flush();

            // ======================================
            // 10. KULLANICILARI SIL
            // ======================================

            userRepository.deleteAll(
                List.of(owner, customer));

            userRepository.flush();
        });
    }
}