package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.berberapp.dto.EmployeeAppointmentResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmployeeAppointmentServiceTest {

    // ==========================================
    // MOCK REPOSITORIES
    // ==========================================

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private EmployeeAppointmentService
        employeeAppointmentService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String EMAIL =
        "employee@example.com";

    private static final Long USER_ID = 10L;

    private static final Long EMPLOYEE_ID = 20L;

    private static final Long SHOP_ID = 30L;

    private static final Long SERVICE_ID = 40L;

    private static final Long CUSTOMER_ID = 50L;

    private static final Long APPOINTMENT_ID = 60L;

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final LocalDate START_DATE =
        LocalDate.of(2026, 12, 1);

    private static final LocalDate END_DATE =
        LocalDate.of(2026, 12, 7);

    private static final List<AppointmentStatus>
        UPCOMING_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED
        );

    // ==========================================
    // TEST ENTITIES
    // ==========================================

    private User account;

    private User customer;

    private Employee employee;

    private BarberShop shop;

    private BarberService barberService;

    private Appointment appointment;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        account = new User();

        ReflectionTestUtils.setField(
            account, "id", USER_ID);

        account.setName("Mehmet Yilmaz");
        account.setEmail(EMAIL);
        account.setPhone("05551234567");
        account.setRole("EMPLOYEE");
        account.setActive(true);
        account.setPasswordChangeRequired(false);

        customer = new User();

        ReflectionTestUtils.setField(
            customer, "id", CUSTOMER_ID);

        customer.setName("Ahmet Demir");
        customer.setEmail("customer@example.com");
        customer.setPhone("05559876543");
        customer.setRole("CUSTOMER");
        customer.setActive(true);

        shop = new BarberShop();

        ReflectionTestUtils.setField(
            shop, "id", SHOP_ID);

        shop.setName("Elite Premium Barber");
        shop.setCity("Samsun");
        shop.setDistrict("Atakum");

        employee = new Employee();

        ReflectionTestUtils.setField(
            employee, "id", EMPLOYEE_ID);

        employee.setName("Mehmet Yilmaz");
        employee.setActive(true);
        employee.setBarberShop(shop);
        employee.setUser(account);

        barberService = new BarberService();

        ReflectionTestUtils.setField(
            barberService, "id", SERVICE_ID);

        barberService.setName("Sac Kesimi");

        barberService.setPrice(
            new BigDecimal("300.00"));

        barberService.setDurationMinutes(30);
        barberService.setActive(true);
        barberService.setBarberShop(shop);

        appointment = new Appointment();

        ReflectionTestUtils.setField(
            appointment, "id", APPOINTMENT_ID);

        appointment.setCustomer(customer);
        appointment.setEmployee(employee);
        appointment.setBarberShop(shop);
        appointment.setService(barberService);

        appointment.setServiceName("Sac Kesimi");

        appointment.setTotalPrice(
            new BigDecimal("300.00"));

        appointment.setDurationMinutes(30);

        appointment.setStartDateTime(
            START_DATE.atTime(10, 0));

        appointment.setEndDateTime(
            START_DATE.atTime(10, 30));

        appointment.setStatus(
            AppointmentStatus.CONFIRMED);

        appointment.setCustomerNote(
            "Yanlar kisa olsun");

        ReflectionTestUtils.setField(
            appointment,
            "createdAt",
            START_DATE.minusDays(1).atTime(12, 0));

        ReflectionTestUtils.setField(
            appointment,
            "updatedAt",
            START_DATE.minusDays(1).atTime(12, 5));
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void mockCurrentUser() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(account));
    }

    private void mockCurrentEmployee() {

        mockCurrentUser();

        when(employeeRepository.findByUserId(USER_ID))
            .thenReturn(Optional.of(employee));
    }

    private void mockAppointmentDetail() {

        mockCurrentEmployee();

        when(appointmentRepository
            .findByIdAndEmployeeId(
                APPOINTMENT_ID,
                EMPLOYEE_ID))

            .thenReturn(Optional.of(appointment));
    }

    private void mockFilteredAppointments(
            AppointmentStatus status,
            List<Appointment> appointments) {

        mockCurrentEmployee();

        when(appointmentRepository
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                END_DATE.plusDays(1).atStartOfDay(),
                status))

            .thenReturn(appointments);
    }

    private void mockUpcomingAppointments(
            int limit,
            List<Appointment> appointments) {

        mockCurrentEmployee();

        when(appointmentRepository
            .findUpcomingEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                eq(UPCOMING_STATUSES),
                eq(PageRequest.of(0, limit))))

            .thenReturn(appointments);
    }

    private void verifyNoAppointmentQuery() {

        verifyNoInteractions(appointmentRepository);
    }

    // ==========================================
    // FILTERED APPOINTMENTS
    // ==========================================

    // TEST 1

    @Test
    void shouldReturnMyAppointments() {

        mockFilteredAppointments(
            null,
            List.of(appointment));

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getMyAppointments(
                    START_DATE,
                    END_DATE,
                    null,
                    EMAIL);

        assertEquals(1, result.size());

        assertEquals(
            APPOINTMENT_ID,
            result.get(0).getId());

        assertEquals(
            EMPLOYEE_ID,
            result.get(0).getEmployeeId());
    }

    // TEST 2

    @Test
    void shouldFilterAppointmentsByStatus() {

        mockFilteredAppointments(
            AppointmentStatus.CONFIRMED,
            List.of(appointment));

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getMyAppointments(
                    START_DATE,
                    END_DATE,
                    AppointmentStatus.CONFIRMED,
                    EMAIL);

        assertEquals(1, result.size());

        assertEquals(
            AppointmentStatus.CONFIRMED,
            result.get(0).getStatus());

        verify(appointmentRepository)
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                END_DATE.plusDays(1).atStartOfDay(),
                AppointmentStatus.CONFIRMED);
    }

    // TEST 3

    @Test
    void shouldReturnEmptyAppointmentList() {

        mockFilteredAppointments(
            null,
            List.of());

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getMyAppointments(
                    START_DATE,
                    END_DATE,
                    null,
                    EMAIL);

        assertTrue(result.isEmpty());
    }

    // TEST 4

    @Test
    void shouldUseEmployeeIdFromAuthenticatedUser() {

        mockFilteredAppointments(
            null,
            List.of(appointment));

        employeeAppointmentService
            .getMyAppointments(
                START_DATE,
                END_DATE,
                null,
                EMAIL);

        verify(userRepository)
            .findByEmail(EMAIL);

        verify(employeeRepository)
            .findByUserId(USER_ID);

        verify(appointmentRepository)
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                END_DATE.plusDays(1).atStartOfDay(),
                null);
    }

    // TEST 5

    @Test
    void shouldIncludeEntireEndDate() {

        mockFilteredAppointments(
            null,
            List.of(appointment));

        employeeAppointmentService
            .getMyAppointments(
                START_DATE,
                END_DATE,
                null,
                EMAIL);

        verify(appointmentRepository)
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                LocalDateTime.of(
                    2026, 12, 1, 0, 0),
                LocalDateTime.of(
                    2026, 12, 8, 0, 0),
                null);
    }

    // TEST 6

    @Test
    void shouldPreserveRepositoryResultOrder() {

        Appointment secondAppointment =
            new Appointment();

        ReflectionTestUtils.setField(
            secondAppointment, "id", 61L);

        secondAppointment.setCustomer(customer);
        secondAppointment.setEmployee(employee);
        secondAppointment.setBarberShop(shop);
        secondAppointment.setService(barberService);

        secondAppointment.setServiceName(
            "Sac Kesimi");

        secondAppointment.setTotalPrice(
            new BigDecimal("300.00"));

        secondAppointment.setDurationMinutes(30);

        secondAppointment.setStartDateTime(
            START_DATE.atTime(11, 0));

        secondAppointment.setEndDateTime(
            START_DATE.atTime(11, 30));

        secondAppointment.setStatus(
            AppointmentStatus.PENDING);

        mockFilteredAppointments(
            null,
            List.of(
                appointment,
                secondAppointment));

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getMyAppointments(
                    START_DATE,
                    END_DATE,
                    null,
                    EMAIL);

        assertEquals(2, result.size());

        assertEquals(
            APPOINTMENT_ID,
            result.get(0).getId());

        assertEquals(
            61L,
            result.get(1).getId());
    }

    // ==========================================
    // APPOINTMENT DETAIL
    // ==========================================

    // TEST 7

    @Test
    void shouldReturnMyAppointmentById() {

        mockAppointmentDetail();

        EmployeeAppointmentResponse result =
            employeeAppointmentService
                .getMyAppointmentById(
                    APPOINTMENT_ID,
                    EMAIL);

        assertNotNull(result);

        assertEquals(
            APPOINTMENT_ID,
            result.getId());

        assertEquals(
            EMPLOYEE_ID,
            result.getEmployeeId());
    }

    // TEST 8

    @Test
    void shouldRejectAppointmentOwnedByAnotherEmployee() {

        mockCurrentEmployee();

        when(appointmentRepository
            .findByIdAndEmployeeId(
                999L,
                EMPLOYEE_ID))

            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> employeeAppointmentService
                    .getMyAppointmentById(
                        999L,
                        EMAIL));

        assertEquals(
            "APPOINTMENT_NOT_FOUND",
            exception.getCode());

        verify(appointmentRepository)
            .findByIdAndEmployeeId(
                999L,
                EMPLOYEE_ID);
    }

    // TEST 9

    @Test
    void shouldRejectNullAppointmentId() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointmentById(
                        null,
                        EMAIL));

        assertEquals(
            "INVALID_APPOINTMENT_ID",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 10

    @Test
    void shouldRejectZeroAppointmentId() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointmentById(
                        0L,
                        EMAIL));

        assertEquals(
            "INVALID_APPOINTMENT_ID",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 11

    @Test
    void shouldRejectNegativeAppointmentId() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointmentById(
                        -1L,
                        EMAIL));

        assertEquals(
            "INVALID_APPOINTMENT_ID",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // ==========================================
    // TODAY APPOINTMENTS
    // ==========================================

    // TEST 12

    @Test
    void shouldReturnTodayAppointments() {

        mockCurrentEmployee();

        when(appointmentRepository
            .findFilteredEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                isNull()))

            .thenReturn(List.of(appointment));

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getTodayAppointments(EMAIL);

        assertEquals(1, result.size());

        assertEquals(
            APPOINTMENT_ID,
            result.get(0).getId());
    }

    // TEST 13

    @Test
    void shouldUseIstanbulDateForTodayAppointments() {

        mockCurrentEmployee();

        when(appointmentRepository
            .findFilteredEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                isNull()))

            .thenReturn(List.of());

        LocalDate before =
            LocalDate.now(ZONE_ID);

        employeeAppointmentService
            .getTodayAppointments(EMAIL);

        LocalDate after =
            LocalDate.now(ZONE_ID);

        ArgumentCaptor<LocalDateTime> startCaptor =
            ArgumentCaptor.forClass(
                LocalDateTime.class);

        ArgumentCaptor<LocalDateTime> endCaptor =
            ArgumentCaptor.forClass(
                LocalDateTime.class);

        verify(appointmentRepository)
            .findFilteredEmployeeAppointments(
                eq(EMPLOYEE_ID),
                startCaptor.capture(),
                endCaptor.capture(),
                isNull());

        LocalDateTime actualStart =
            startCaptor.getValue();

        assertTrue(
            actualStart.equals(
                before.atStartOfDay())

            || actualStart.equals(
                after.atStartOfDay()));

        assertEquals(
            actualStart.plusDays(1),
            endCaptor.getValue());
    }

    // TEST 14

    @Test
    void shouldReturnEmptyTodayAppointments() {

        mockCurrentEmployee();

        when(appointmentRepository
            .findFilteredEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                isNull()))

            .thenReturn(List.of());

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getTodayAppointments(EMAIL);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // UPCOMING APPOINTMENTS
    // ==========================================

    // TEST 15

    @Test
    void shouldReturnUpcomingAppointments() {

        mockUpcomingAppointments(
            10,
            List.of(appointment));

        List<EmployeeAppointmentResponse> result =
            employeeAppointmentService
                .getUpcomingAppointments(
                    10,
                    EMAIL);

        assertEquals(1, result.size());

        assertEquals(
            APPOINTMENT_ID,
            result.get(0).getId());
    }

    // TEST 16

    @Test
    void shouldUseDefaultUpcomingLimit() {

        mockUpcomingAppointments(
            20,
            List.of());

        employeeAppointmentService
            .getUpcomingAppointments(
                null,
                EMAIL);

        verify(appointmentRepository)
            .findUpcomingEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                eq(UPCOMING_STATUSES),
                eq(PageRequest.of(0, 20)));
    }

    // TEST 17

    @Test
    void shouldAcceptMaximumUpcomingLimit() {

        mockUpcomingAppointments(
            100,
            List.of());

        employeeAppointmentService
            .getUpcomingAppointments(
                100,
                EMAIL);

        verify(appointmentRepository)
            .findUpcomingEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                eq(UPCOMING_STATUSES),
                eq(PageRequest.of(0, 100)));
    }

    // TEST 18

    @Test
    void shouldAcceptMinimumUpcomingLimit() {

        mockUpcomingAppointments(
            1,
            List.of());

        employeeAppointmentService
            .getUpcomingAppointments(
                1,
                EMAIL);

        verify(appointmentRepository)
            .findUpcomingEmployeeAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                eq(UPCOMING_STATUSES),
                eq(PageRequest.of(0, 1)));
    }

    // TEST 19

    @Test
    void shouldRejectZeroUpcomingLimit() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getUpcomingAppointments(
                        0,
                        EMAIL));

        assertEquals(
            "INVALID_LIMIT",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 20

    @Test
    void shouldRejectNegativeUpcomingLimit() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getUpcomingAppointments(
                        -10,
                        EMAIL));

        assertEquals(
            "INVALID_LIMIT",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 21

    @Test
    void shouldRejectUpcomingLimitGreaterThan100() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getUpcomingAppointments(
                        101,
                        EMAIL));

        assertEquals(
            "INVALID_LIMIT",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 22

    @Test
    void shouldUseCorrectUpcomingStatusesAndTime() {

        mockUpcomingAppointments(
            20,
            List.of());

        LocalDateTime before =
            LocalDateTime.now(ZONE_ID);

        employeeAppointmentService
            .getUpcomingAppointments(
                null,
                EMAIL);

        LocalDateTime after =
            LocalDateTime.now(ZONE_ID);

        ArgumentCaptor<LocalDateTime> timeCaptor =
            ArgumentCaptor.forClass(
                LocalDateTime.class);

        ArgumentCaptor<Pageable> pageableCaptor =
            ArgumentCaptor.forClass(
                Pageable.class);

        verify(appointmentRepository)
            .findUpcomingEmployeeAppointments(
                eq(EMPLOYEE_ID),
                timeCaptor.capture(),
                eq(List.of(
                    AppointmentStatus.PENDING,
                    AppointmentStatus.CONFIRMED)),
                pageableCaptor.capture());

        LocalDateTime actualTime =
            timeCaptor.getValue();

        assertFalse(actualTime.isBefore(before));

        assertFalse(actualTime.isAfter(after));

        assertEquals(
            0,
            pageableCaptor.getValue()
                .getPageNumber());

        assertEquals(
            20,
            pageableCaptor.getValue()
                .getPageSize());
    }

    // ==========================================
    // DATE VALIDATION
    // ==========================================

    // TEST 23

    @Test
    void shouldRejectNullStartDate() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointments(
                        null,
                        END_DATE,
                        null,
                        EMAIL));

        assertEquals(
            "DATE_RANGE_REQUIRED",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 24

    @Test
    void shouldRejectNullEndDate() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointments(
                        START_DATE,
                        null,
                        null,
                        EMAIL));

        assertEquals(
            "DATE_RANGE_REQUIRED",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 25

    @Test
    void shouldRejectReversedDateRange() {

        mockCurrentEmployee();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointments(
                        END_DATE,
                        START_DATE,
                        null,
                        EMAIL));

        assertEquals(
            "INVALID_DATE_RANGE",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 26

    @Test
    void shouldAcceptSingleDayDateRange() {

        mockCurrentEmployee();

        when(appointmentRepository
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                START_DATE.plusDays(1).atStartOfDay(),
                null))

            .thenReturn(List.of());

        assertDoesNotThrow(
            () -> employeeAppointmentService
                .getMyAppointments(
                    START_DATE,
                    START_DATE,
                    null,
                    EMAIL));

        verify(appointmentRepository)
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                START_DATE.plusDays(1).atStartOfDay(),
                null);
    }

    // TEST 27

    @Test
    void shouldAcceptExactly31Days() {

        mockCurrentEmployee();

        LocalDate endDate =
            START_DATE.plusDays(30);

        when(appointmentRepository
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay(),
                null))

            .thenReturn(List.of());

        assertDoesNotThrow(
            () -> employeeAppointmentService
                .getMyAppointments(
                    START_DATE,
                    endDate,
                    null,
                    EMAIL));

        verify(appointmentRepository)
            .findFilteredEmployeeAppointments(
                EMPLOYEE_ID,
                START_DATE.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay(),
                null);
    }

    // TEST 28

    @Test
    void shouldRejectDateRangeGreaterThan31Days() {

        mockCurrentEmployee();

        LocalDate endDate =
            START_DATE.plusDays(31);

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> employeeAppointmentService
                    .getMyAppointments(
                        START_DATE,
                        endDate,
                        null,
                        EMAIL));

        assertEquals(
            "DATE_RANGE_TOO_LARGE",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // ==========================================
    // ACCOUNT SECURITY
    // ==========================================

    // TEST 29

    @Test
    void shouldRejectNullEmail() {

        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments(null));

        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());

        verifyNoInteractions(
            userRepository,
            employeeRepository,
            appointmentRepository);
    }

    // TEST 30

    @Test
    void shouldRejectBlankEmail() {

        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments("   "));

        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());

        verifyNoInteractions(
            userRepository,
            employeeRepository,
            appointmentRepository);
    }

    // TEST 31

    @Test
    void shouldRejectMissingUser() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.empty());

        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments(EMAIL));

        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            appointmentRepository);
    }

    // TEST 32

    @Test
    void shouldRejectInactiveAccount() {

        account.setActive(false);

        mockCurrentUser();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments(EMAIL));

        assertEquals(
            "ACCOUNT_INACTIVE",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            appointmentRepository);
    }

    // TEST 33

    @Test
    void shouldRejectNonEmployeeRole() {

        mockCurrentUser();

        for (String role : List.of(
                "CUSTOMER",
                "ADMIN",
                "BARBER_OWNER")) {

            account.setRole(role);

            ForbiddenException exception =
                assertThrows(
                    ForbiddenException.class,
                    () -> employeeAppointmentService
                        .getTodayAppointments(EMAIL));

            assertEquals(
                "EMPLOYEE_ROLE_REQUIRED",
                exception.getCode());
        }

        verifyNoInteractions(
            employeeRepository,
            appointmentRepository);
    }

    // TEST 34

    @Test
    void shouldRejectRequiredPasswordChange() {

        account.setPasswordChangeRequired(true);

        mockCurrentUser();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments(EMAIL));

        assertEquals(
            "PASSWORD_CHANGE_REQUIRED",
            exception.getCode());

        verifyNoInteractions(
            employeeRepository,
            appointmentRepository);
    }

    // TEST 35

    @Test
    void shouldRejectUnlinkedEmployeeAccount() {

        mockCurrentUser();

        when(employeeRepository
            .findByUserId(USER_ID))

            .thenReturn(Optional.empty());

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments(EMAIL));

        assertEquals(
            "EMPLOYEE_ACCOUNT_NOT_LINKED",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // TEST 36

    @Test
    void shouldRejectInactiveEmployee() {

        employee.setActive(false);

        mockCurrentEmployee();

        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> employeeAppointmentService
                    .getTodayAppointments(EMAIL));

        assertEquals(
            "EMPLOYEE_INACTIVE",
            exception.getCode());

        verifyNoAppointmentQuery();
    }

    // ==========================================
    // DTO AND DATA CONSISTENCY
    // ==========================================

    // TEST 37

    @Test
    void shouldMapCustomerEmployeeAndShopInformation() {

        mockAppointmentDetail();

        EmployeeAppointmentResponse result =
            employeeAppointmentService
                .getMyAppointmentById(
                    APPOINTMENT_ID,
                    EMAIL);

        assertEquals(
            CUSTOMER_ID,
            result.getCustomerId());

        assertEquals(
            "Ahmet Demir",
            result.getCustomerName());

        assertEquals(
            EMPLOYEE_ID,
            result.getEmployeeId());

        assertEquals(
            "Mehmet Yilmaz",
            result.getEmployeeName());

        assertEquals(
            SHOP_ID,
            result.getShopId());

        assertEquals(
            "Elite Premium Barber",
            result.getShopName());

        assertEquals(
            SERVICE_ID,
            result.getServiceId());
    }

    // TEST 38

    @Test
    void shouldPreserveAppointmentSnapshotValues() {

        barberService.setName(
            "Premium Sac Kesimi");

        barberService.setPrice(
            new BigDecimal("500.00"));

        barberService.setDurationMinutes(60);

        mockAppointmentDetail();

        EmployeeAppointmentResponse result =
            employeeAppointmentService
                .getMyAppointmentById(
                    APPOINTMENT_ID,
                    EMAIL);

        assertEquals(
            "Sac Kesimi",
            result.getServiceName());

        assertEquals(
            new BigDecimal("300.00"),
            result.getTotalPrice());

        assertEquals(
            30,
            result.getDurationMinutes());
    }

    // TEST 39

    @Test
    void shouldMapAppointmentNotesAndStatus() {

        appointment.setStatus(
            AppointmentStatus.CANCELLED);

        appointment.setCancellationReason(
            "Musteri gelemeyecek");

        mockAppointmentDetail();

        EmployeeAppointmentResponse result =
            employeeAppointmentService
                .getMyAppointmentById(
                    APPOINTMENT_ID,
                    EMAIL);

        assertEquals(
            AppointmentStatus.CANCELLED,
            result.getStatus());

        assertEquals(
            "Yanlar kisa olsun",
            result.getCustomerNote());

        assertEquals(
            "Musteri gelemeyecek",
            result.getCancellationReason());
    }

    // TEST 40

    @Test
    void shouldMapAppointmentDateAndAuditFields() {

        mockAppointmentDetail();

        EmployeeAppointmentResponse result =
            employeeAppointmentService
                .getMyAppointmentById(
                    APPOINTMENT_ID,
                    EMAIL);

        assertEquals(
            appointment.getStartDateTime(),
            result.getStartDateTime());

        assertEquals(
            appointment.getEndDateTime(),
            result.getEndDateTime());

        assertEquals(
            appointment.getCreatedAt(),
            result.getCreatedAt());

        assertEquals(
            appointment.getUpdatedAt(),
            result.getUpdatedAt());

        assertNull(
            result.getCancellationReason());

        verify(appointmentRepository, never())
            .save(any(Appointment.class));

        verify(appointmentRepository, never())
            .saveAndFlush(any(Appointment.class));
    }
}