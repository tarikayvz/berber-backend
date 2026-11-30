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
import com.berberapp.dto.AppointmentResponse;

import com.berberapp.exception.BusinessException;

import com.berberapp.service.AppointmentService;

class AppointmentConcurrencyTest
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
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User owner;
    private User customer1;
    private User customer2;

    private BarberShop shop;

    private Employee employee1;
    private Employee employee2;

    private BarberService service;

    private LocalDate testDate;

    private ExecutorService executor;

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

            customer1 = createUser(
                "Customer One",
                "customer1-" + unique + "@test.com",
                "CUSTOMER");

            customer2 = createUser(
                "Customer Two",
                "customer2-" + unique + "@test.com",
                "CUSTOMER");

            shop = new BarberShop();

            shop.setName("Concurrency Test Barber");
            shop.setCity("Gumushane");
            shop.setDistrict("Kelkit");
            shop.setAddress("Test Adres");
            shop.setPhone("05551234567");
            shop.setOwner(owner);

            shop =
                barberShopRepository.saveAndFlush(shop);

            employee1 = createEmployee("Mehmet Yilmaz");

            employee2 = createEmployee("Ali Demir");

            service = new BarberService();

            service.setName("Sac Kesimi");
            service.setDescription("Test Hizmeti");
            service.setPrice(new BigDecimal("300.00"));
            service.setDurationMinutes(30);
            service.setActive(true);
            service.setBarberShop(shop);

            service =
                barberServiceRepository
                    .saveAndFlush(service);

            assignService(employee1);

            assignService(employee2);

            createWorkingHours(employee1);

            createWorkingHours(employee2);
        });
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

        Employee employee = new Employee();

        employee.setName(name);
        employee.setPhone("05554443322");
        employee.setSpecialization("Sac Kesimi");
        employee.setActive(true);
        employee.setBarberShop(shop);

        return employeeRepository
            .saveAndFlush(employee);
    }

    private void assignService(Employee employee) {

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
            testDate.getDayOfWeek());

        hours.setStartTime(
            LocalTime.of(9, 0));

        hours.setEndTime(
            LocalTime.of(17, 0));

        hours.setWorkingDay(true);

        workingHoursRepository.saveAndFlush(hours);
    }

    private AppointmentRequest createRequest(
            Long employeeId,
            LocalDateTime startDateTime) {

        AppointmentRequest request =
            new AppointmentRequest();

        request.setEmployeeId(employeeId);
        request.setServiceId(service.getId());
        request.setStartDateTime(startDateTime);
        request.setCustomerNote("Concurrency Test");

        return request;
    }

    // ==========================================
    // TEST SONUCU
    // ==========================================

    private record BookingResult(
        int statusCode,
        Long appointmentId
    ) {}

    // ==========================================
    // RANDEVU OLUSTURMA GOREVI
    // ==========================================

    private Callable<BookingResult> bookingTask(
            String email,
            AppointmentRequest request,
            CountDownLatch readyLatch,
            CountDownLatch startLatch) {

        return () -> {

            readyLatch.countDown();

            if (!startLatch.await(
                    10, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                    "Start latch timeout");
            }

            try {

                AppointmentResponse response =
                    appointmentService
                        .createAppointment(
                            request,
                            email);

                return new BookingResult(
                    201,
                    response.getId());

            } catch (BusinessException exception) {

                return new BookingResult(
                    exception.getStatus().value(),
                    null);

            } catch (ResponseStatusException exception) {

                return new BookingResult(
                    exception.getStatusCode().value(),
                    null);
            }
        };
    }

    // ==========================================
    // IKI GOREVI ES ZAMANLI CALISTIR
    // ==========================================

    private List<BookingResult> runConcurrentBookings(
            String email1,
            AppointmentRequest request1,
            String email2,
            AppointmentRequest request2)
            throws Exception {

        CountDownLatch readyLatch =
            new CountDownLatch(2);

        CountDownLatch startLatch =
            new CountDownLatch(1);

        Future<BookingResult> future1 =
            executor.submit(
                bookingTask(
                    email1,
                    request1,
                    readyLatch,
                    startLatch));

        Future<BookingResult> future2 =
            executor.submit(
                bookingTask(
                    email2,
                    request2,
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

        BookingResult result1 =
            future1.get(30, TimeUnit.SECONDS);

        BookingResult result2 =
            future2.get(30, TimeUnit.SECONDS);

        System.out.println(
            "Booking 1: " + result1);

        System.out.println(
            "Booking 2: " + result2);

        return List.of(result1, result2);
    }

    // ==========================================
    // SONUCLARI KONTROL ET
    // ==========================================

    private void assertBookingResults(
            List<BookingResult> results,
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

        assertEquals(
            expectedSuccess,
            appointmentRepository
                .findByBarberShopIdOrderByStartDateTimeAsc(
                    shop.getId())
                .size());
    }

    // ==========================================
    // TEST 1
    // IKI MUSTERI - AYNI CALISAN - AYNI SAAT
    // ==========================================

    @Test
    void shouldPreventDoubleBookingForSameEmployee()
            throws Exception {

        LocalDateTime start =
            testDate.atTime(10, 0);

        AppointmentRequest request1 =
            createRequest(
                employee1.getId(), start);

        AppointmentRequest request2 =
            createRequest(
                employee1.getId(), start);

        List<BookingResult> results =
            runConcurrentBookings(
                customer1.getEmail(),
                request1,
                customer2.getEmail(),
                request2);

        assertBookingResults(results, 1, 1);
    }

    // ==========================================
    // TEST 2
    // AYNI MUSTERI - IKI CALISAN - AYNI SAAT
    // ==========================================

    @Test
    void shouldPreventDoubleBookingForSameCustomer()
            throws Exception {

        LocalDateTime start =
            testDate.atTime(10, 0);

        AppointmentRequest request1 =
            createRequest(
                employee1.getId(), start);

        AppointmentRequest request2 =
            createRequest(
                employee2.getId(), start);

        List<BookingResult> results =
            runConcurrentBookings(
                customer1.getEmail(),
                request1,
                customer1.getEmail(),
                request2);

        assertBookingResults(results, 1, 1);
    }

    // ==========================================
    // TEST 3
    // IKI MUSTERI - IKI CALISAN - AYNI SAAT
    // ==========================================

    @Test
    void shouldAllowDifferentCustomersAndEmployees()
            throws Exception {

        LocalDateTime start =
            testDate.atTime(10, 0);

        AppointmentRequest request1 =
            createRequest(
                employee1.getId(), start);

        AppointmentRequest request2 =
            createRequest(
                employee2.getId(), start);

        List<BookingResult> results =
            runConcurrentBookings(
                customer1.getEmail(),
                request1,
                customer2.getEmail(),
                request2);

        assertBookingResults(results, 2, 0);
    }

    // ==========================================
    // TEST 4
    // IKI MUSTERI - AYNI CALISAN - FARKLI SAAT
    // ==========================================

    @Test
    void shouldAllowNonOverlappingAppointments()
            throws Exception {

        AppointmentRequest request1 =
            createRequest(
                employee1.getId(),
                testDate.atTime(10, 0));

        AppointmentRequest request2 =
            createRequest(
                employee1.getId(),
                testDate.atTime(10, 30));

        List<BookingResult> results =
            runConcurrentBookings(
                customer1.getEmail(),
                request1,
                customer2.getEmail(),
                request2);

        assertBookingResults(results, 2, 0);
    }

    // ==========================================
    // TEST SONRASI TEMIZLIK
    // ==========================================

    @AfterEach
    void tearDown() throws InterruptedException {

        // 1. Thread'leri sonlandir.

        if (executor != null) {

            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(
                    30, TimeUnit.SECONDS),
                "Thread'ler sonlandirilamadi");
        }

        if (shop == null || shop.getId() == null) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            // ======================================
            // 2. BILDIRIMLERI SIL
            // YENI EKLENEN KISIM
            // ======================================

            for (User user :
                    List.of(owner, customer1, customer2)) {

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
                    .findByBarberShopIdOrderByStartDateTimeAsc(
                        shop.getId()));

            appointmentRepository.flush();

            // ======================================
            // 4. HIZMET ATAMALARI VE CALISMA SAATLERI
            // ======================================

            for (Employee employee :
                    List.of(employee1, employee2)) {

                assignmentRepository.deleteAll(
                    assignmentRepository
                        .findByEmployeeId(
                            employee.getId()));

                workingHoursRepository.deleteAll(
                    workingHoursRepository
                        .findByEmployeeId(
                            employee.getId()));
            }

            assignmentRepository.flush();
            workingHoursRepository.flush();

            // ======================================
            // 5. CALISANLARI SIL
            // ======================================

            employeeRepository.deleteAll(
                List.of(employee1, employee2));

            employeeRepository.flush();

            // ======================================
            // 6. HIZMETI SIL
            // ======================================

            barberServiceRepository.delete(service);
            barberServiceRepository.flush();

            // ======================================
            // 7. ISLETMEYI SIL
            // ======================================

            barberShopRepository.delete(shop);
            barberShopRepository.flush();

            // ======================================
            // 8. KULLANICILARI SIL
            // ======================================

            userRepository.deleteAll(
                List.of(owner, customer1, customer2));

            userRepository.flush();
        });
    }
}