package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import com.berberapp.dto.EmployeeWorkingHoursRequest;

import com.berberapp.exception.BusinessException;

import com.berberapp.service.AppointmentService;
import com.berberapp.service.EmployeeService;
import com.berberapp.service.BarberServiceManagement;
import com.berberapp.service.EmployeeServiceAssignmentService;
import com.berberapp.service.EmployeeWorkingHoursService;

class AppointmentManagementConcurrencyTest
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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private BarberServiceManagement barberServiceManagement;

    @Autowired
    private EmployeeServiceAssignmentService assignmentService;

    @Autowired
    private EmployeeWorkingHoursService workingHoursService;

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

            shop.setName("Management Test Barber");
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

            assignmentRepository.saveAndFlush(
                assignment);

            EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

            hours.setEmployee(employee);

            hours.setDayOfWeek(
                testDate.getDayOfWeek());

            hours.setStartTime(LocalTime.of(9, 0));
            hours.setEndTime(LocalTime.of(17, 0));
            hours.setWorkingDay(true);

            workingHoursRepository.saveAndFlush(hours);
        });

        setupCompleted = true;
    }

    // ==========================================
    // KULLANICI OLUSTUR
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

    // ==========================================
    // ISLEM SONUCU
    // ==========================================

    private record OperationResult(
        String operation,
        int statusCode
    ) {}

    // ==========================================
    // GENEL ISLEM CALISTIRICI
    // ==========================================

    private OperationResult executeOperation(
            String operation,
            int successCode,
            Runnable action) {

        try {

            action.run();

            return new OperationResult(
                operation,
                successCode);

        } catch (BusinessException exception) {

            return new OperationResult(
                operation,
                exception.getStatus().value());

        } catch (ResponseStatusException exception) {

            return new OperationResult(
                operation,
                exception.getStatusCode().value());
        }
    }

    // ==========================================
    // RANDEVU OLUSTUR
    // ==========================================

    private OperationResult bookAppointment() {

        return executeOperation(
            "APPOINTMENT",
            201,
            () -> {

                AppointmentRequest request =
                    new AppointmentRequest();

                request.setEmployeeId(
                    employee.getId());

                request.setServiceId(
                    service.getId());

                request.setStartDateTime(
                    testDate.atTime(10, 0));

                request.setCustomerNote(
                    "Management Concurrency Test");

                appointmentService.createAppointment(
                    request,
                    customer.getEmail());
            });
    }

    // ==========================================
    // CALISANI PASIFLESTIR
    // ==========================================

    private OperationResult deactivateEmployee() {

        return executeOperation(
            "DEACTIVATE_EMPLOYEE",
            200,
            () -> employeeService.deactivateEmployee(
                employee.getId(),
                owner.getEmail()));
    }

    // ==========================================
    // HIZMETI PASIFLESTIR
    // ==========================================

    private OperationResult deactivateService() {

        return executeOperation(
            "DEACTIVATE_SERVICE",
            200,
            () -> barberServiceManagement
                .deactivateService(
                    service.getId(),
                    owner.getEmail()));
    }

    // ==========================================
    // HIZMET ESLESTIRMESINI KALDIR
    // ==========================================

    private OperationResult removeAssignment() {

        return executeOperation(
            "REMOVE_ASSIGNMENT",
            204,
            () -> assignmentService.removeService(
                employee.getId(),
                service.getId(),
                owner.getEmail()));
    }

    // ==========================================
    // CALISMA SAATLERINI DEGISTIR
    // ==========================================

    private OperationResult changeWorkingHours() {

        return executeOperation(
            "CHANGE_WORKING_HOURS",
            200,
            () -> {

                EmployeeWorkingHoursRequest request =
                    new EmployeeWorkingHoursRequest();

                request.setDayOfWeek(
                    testDate.getDayOfWeek());

                request.setWorkingDay(true);

                request.setStartTime(
                    LocalTime.of(12, 0));

                request.setEndTime(
                    LocalTime.of(17, 0));

                workingHoursService.saveWorkingHours(
                    employee.getId(),
                    request,
                    owner.getEmail());
            });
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
    // ES ZAMANLI ISLEMLERI CALISTIR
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
    // RANDEVU SAYISI
    // ==========================================

    private int appointmentCount() {

        return appointmentRepository
            .findByEmployeeIdOrderByStartDateTimeAsc(
                employee.getId())
            .size();
    }

    // ==========================================
    // VERITABANINDAN GUNCEL CALISANI GETIR
    // ==========================================

    private Employee getCurrentEmployee() {

        return employeeRepository
            .findById(employee.getId())
            .orElseThrow();
    }

    // ==========================================
    // VERITABANINDAN GUNCEL HIZMETI GETIR
    // ==========================================

    private BarberService getCurrentService() {

        return barberServiceRepository
            .findById(service.getId())
            .orElseThrow();
    }

    // ==========================================
    // SONUCLARI KONTROL ET
    // ==========================================

    private boolean assertValidOutcome(
            List<OperationResult> results,
            int managementSuccessCode,
            int bookingFailureCode) {

        OperationResult booking = results.get(0);

        OperationResult management = results.get(1);

        boolean bookingWon =
            booking.statusCode() == 201
            && management.statusCode() == 409;

        boolean managementWon =
            booking.statusCode() == bookingFailureCode
            && management.statusCode()
                == managementSuccessCode;

        assertTrue(
            bookingWon || managementWon,
            "Beklenmeyen sonuc: " + results);

        assertEquals(
            bookingWon ? 1 : 0,
            appointmentCount());

        return bookingWon;
    }

    // ==========================================
    // TEST 1
    // RANDEVU VE CALISAN PASIFLESTIRME
    // ==========================================

    @Test
    void shouldPreventBookingAndEmployeeDeactivation()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(
                this::bookAppointment,
                this::deactivateEmployee);

        boolean bookingWon =
            assertValidOutcome(
                results, 200, 400);

        assertEquals(
            bookingWon,
            getCurrentEmployee().isActive());
    }

    // ==========================================
    // TEST 2
    // RANDEVU VE HIZMET PASIFLESTIRME
    // ==========================================

    @Test
    void shouldPreventBookingAndServiceDeactivation()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(
                this::bookAppointment,
                this::deactivateService);

        boolean bookingWon =
            assertValidOutcome(
                results, 200, 400);

        assertEquals(
            bookingWon,
            getCurrentService().isActive());
    }

    // ==========================================
    // TEST 3
    // RANDEVU VE ESLESTIRME KALDIRMA
    // ==========================================

    @Test
    void shouldPreventBookingAndAssignmentRemoval()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(
                this::bookAppointment,
                this::removeAssignment);

        boolean bookingWon =
            assertValidOutcome(
                results, 204, 400);

        boolean assignmentExists =
            assignmentRepository
                .existsByEmployeeIdAndServiceId(
                    employee.getId(),
                    service.getId());

        assertEquals(
            bookingWon,
            assignmentExists);
    }

    // ==========================================
    // TEST 4
    // RANDEVU VE CALISMA SAATI DEGISIKLIGI
    // ==========================================

    @Test
    void shouldPreventBookingAndWorkingHoursChange()
            throws Exception {

        List<OperationResult> results =
            runConcurrentOperations(
                this::bookAppointment,
                this::changeWorkingHours);

        boolean bookingWon =
            assertValidOutcome(
                results, 200, 409);

        EmployeeWorkingHours currentHours =
            workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                    employee.getId(),
                    testDate.getDayOfWeek())
                .orElseThrow();

        LocalTime expectedStartTime =
            bookingWon
                ? LocalTime.of(9, 0)
                : LocalTime.of(12, 0);

        assertEquals(
            expectedStartTime,
            currentHours.getStartTime());

        assertEquals(
            LocalTime.of(17, 0),
            currentHours.getEndTime());

        assertTrue(currentHours.isWorkingDay());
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
            // 4. HIZMET ATAMALARINI SIL
            // ======================================

            assignmentRepository.deleteAll(
                assignmentRepository.findByEmployeeId(
                    employee.getId()));

            assignmentRepository.flush();

            // ======================================
            // 5. CALISMA SAATLERINI SIL
            // ======================================

            workingHoursRepository.deleteAll(
                workingHoursRepository.findByEmployeeId(
                    employee.getId()));

            workingHoursRepository.flush();

            // ======================================
            // 6. CALISANI SIL
            // ======================================

            employeeRepository.deleteById(
                employee.getId());

            employeeRepository.flush();

            // ======================================
            // 7. HIZMETI SIL
            // ======================================

            barberServiceRepository.deleteById(
                service.getId());

            barberServiceRepository.flush();

            // ======================================
            // 8. ISLETMEYI SIL
            // ======================================

            barberShopRepository.deleteById(
                shop.getId());

            barberShopRepository.flush();

            // ======================================
            // 9. KULLANICILARI SIL
            // ======================================

            userRepository.deleteById(owner.getId());
            userRepository.deleteById(customer.getId());

            userRepository.flush();
        });
    }
}