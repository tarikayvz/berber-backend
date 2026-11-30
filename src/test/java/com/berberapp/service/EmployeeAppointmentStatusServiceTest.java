package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.ArgumentMatchers.*;

import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import java.time.LocalDateTime;

import java.time.ZoneId;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;

import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;

import org.mockito.Mock;

import org.mockito.InOrder;

import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import com.berberapp.dto.EmployeeAppointmentResponse;

import com.berberapp.entity.Appointment;

import com.berberapp.entity.BarberService;

import com.berberapp.entity.BarberShop;

import com.berberapp.entity.Employee;

import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;

import com.berberapp.exception.ConflictException;

import com.berberapp.exception.ForbiddenException;

import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;

import com.berberapp.repository.EmployeeRepository;

import com.berberapp.repository.UserRepository;

import com.berberapp.security.AuthenticatedUserPrincipal;

import jakarta.persistence.EntityManager;

import jakarta.persistence.LockModeType;

@ExtendWith(MockitoExtension.class)

class EmployeeAppointmentStatusServiceTest {

    // ==========================================

    // MOCK DEPENDENCIES

    // ==========================================

    @Mock

    private AppointmentRepository appointmentRepository;

    @Mock

    private UserRepository userRepository;

    @Mock

    private EmployeeRepository employeeRepository;

    @Mock

    private AppointmentNotificationService

        appointmentNotificationService;

    @Mock

    private EntityManager entityManager;

    @InjectMocks

    private AppointmentStatusService

        appointmentStatusService;

    // ==========================================

    // CONSTANTS

    // ==========================================

    private static final ZoneId ZONE_ID =

        ZoneId.of("Europe/Istanbul");

    private static final String EMAIL =

        "employee@example.com";

    private static final Long USER_ID = 10L;

    private static final Long EMPLOYEE_ID = 20L;

    private static final Long SHOP_ID = 30L;

    private static final Long SERVICE_ID = 40L;

    private static final Long CUSTOMER_ID = 50L;

    private static final Long APPOINTMENT_ID = 60L;

    // ==========================================

    // TEST DATA

    // ==========================================

    private AuthenticatedUserPrincipal principal;

    private User employeeAccount;

    private User customer;

    private Employee employee;

    private BarberShop shop;

    private BarberService barberService;

    private Appointment appointment;

    private LocalDateTime now;

    // ==========================================

    // SETUP

    // ==========================================

    @BeforeEach

    void setUp() {

        now = LocalDateTime.now(ZONE_ID);

        principal = new AuthenticatedUserPrincipal(USER_ID, EMAIL, "EMPLOYEE", 0L);

        // Employee account

        employeeAccount = new User();

        ReflectionTestUtils.setField(

            employeeAccount,

            "id",

            USER_ID);

        employeeAccount.setName("Mehmet Yilmaz");

        employeeAccount.setEmail(EMAIL);

        employeeAccount.setPhone("05551234567");

        employeeAccount.setRole("EMPLOYEE");

        employeeAccount.setActive(true);

        employeeAccount.setPasswordChangeRequired(false);

        // Customer

        customer = new User();

        ReflectionTestUtils.setField(

            customer,

            "id",

            CUSTOMER_ID);

        customer.setName("Ahmet Demir");

        customer.setEmail("customer@example.com");

        customer.setRole("CUSTOMER");

        customer.setActive(true);

        // Barber shop

        shop = new BarberShop();

        ReflectionTestUtils.setField(

            shop,

            "id",

            SHOP_ID);

        shop.setName("Elite Premium Barber");

        shop.setCity("Samsun");

        shop.setDistrict("Atakum");

        // Employee

        employee = new Employee();

        employee.setId(EMPLOYEE_ID);

        employee.setName("Mehmet Yilmaz");

        employee.setActive(true);

        employee.setUser(employeeAccount);

        employee.setBarberShop(shop);

        // Barber service

        barberService = new BarberService();

        ReflectionTestUtils.setField(

            barberService,

            "id",

            SERVICE_ID);

        barberService.setName("Sac Kesimi");

        barberService.setPrice(

            new BigDecimal("300.00"));

        barberService.setDurationMinutes(30);

        barberService.setActive(true);

        barberService.setBarberShop(shop);

        // Appointment

        appointment = new Appointment();

        ReflectionTestUtils.setField(

            appointment,

            "id",

            APPOINTMENT_ID);

        appointment.setCustomer(customer);

        appointment.setEmployee(employee);

        appointment.setBarberShop(shop);

        appointment.setService(barberService);

        appointment.setServiceName("Sac Kesimi");

        appointment.setTotalPrice(

            new BigDecimal("300.00"));

        appointment.setDurationMinutes(30);

        appointment.setStartDateTime(

            now.minusMinutes(10));

        appointment.setEndDateTime(

            now.plusMinutes(20));

        appointment.setStatus(

            AppointmentStatus.CONFIRMED);

        appointment.setCustomerNote(

            "Yanlar kisa olsun");

    }

    // ==========================================

    // HELPER METHODS

    // ==========================================

    private void mockCurrentUser() {

        when(userRepository.findByEmail(EMAIL))

            .thenReturn(

                Optional.of(employeeAccount));

    }

    private void mockEmployeeLock() {

        mockCurrentUser();

        when(employeeRepository

                .findByUserIdForUpdate(USER_ID))

            .thenReturn(

                Optional.of(employee));

    }

    private void mockAccountLocks() {

        mockEmployeeLock();

        when(userRepository

                .findByIdForUpdate(USER_ID))

            .thenReturn(

                Optional.of(employeeAccount));

    }

    private void mockAppointmentLock() {

        mockAccountLocks();

        when(appointmentRepository

                .findByIdAndEmployeeIdForUpdate(

                    APPOINTMENT_ID,

                    EMPLOYEE_ID))

            .thenReturn(

                Optional.of(appointment));

    }

    private void mockSuccessfulUpdate() {

        mockAppointmentLock();

        when(appointmentRepository

                .saveAndFlush(appointment))

            .thenReturn(appointment);

    }

    private void setAppointmentTime(

            LocalDateTime start,

            LocalDateTime end) {

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(end);

    }

    private void verifyNoUpdateOrNotification() {

        verify(appointmentRepository, never())

            .saveAndFlush(any(Appointment.class));

        verifyNoInteractions(

            appointmentNotificationService);

    }

    // ==========================================

    // START APPOINTMENT TESTS

    // ==========================================

    // TEST 1

    @Test

    void shouldStartConfirmedAppointment() {

        mockSuccessfulUpdate();

        EmployeeAppointmentResponse response =

            appointmentStatusService

                .startByEmployee(

                    APPOINTMENT_ID,

                    principal);

        assertEquals(

            AppointmentStatus.IN_PROGRESS,

            response.getStatus());

        assertEquals(

            AppointmentStatus.IN_PROGRESS,

            appointment.getStatus());

        assertEquals(

            APPOINTMENT_ID,

            response.getId());

        verify(appointmentRepository)

            .saveAndFlush(appointment);

    }

    // TEST 2

    @Test

    void shouldNotifyCustomerWhenAppointmentStarts() {

        mockSuccessfulUpdate();

        appointmentStatusService

            .startByEmployee(

                APPOINTMENT_ID,

                principal);

        verify(appointmentNotificationService)

            .notifyAppointmentStarted(appointment);

        verifyNoMoreInteractions(

            appointmentNotificationService);

    }

    // TEST 3

    @Test

    void shouldRejectStartingPendingAppointment() {

        appointment.setStatus(

            AppointmentStatus.PENDING);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 4

    @Test

    void shouldRejectStartingCancelledAppointment() {

        appointment.setStatus(

            AppointmentStatus.CANCELLED);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 5

    @Test

    void shouldRejectStartingCompletedAppointment() {

        appointment.setStatus(

            AppointmentStatus.COMPLETED);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 6

    @Test

    void shouldRejectStartingAppointmentTwice() {

        appointment.setStatus(

            AppointmentStatus.IN_PROGRESS);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 7

    @Test

    void shouldRejectStartingBeforeStartTime() {

        setAppointmentTime(

            now.plusMinutes(30),

            now.plusMinutes(60));

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "APPOINTMENT_NOT_STARTED",

            exception.getCode());

        assertEquals(

            AppointmentStatus.CONFIRMED,

            appointment.getStatus());

        verifyNoUpdateOrNotification();

    }

    // TEST 8

    @Test

    void shouldRejectStartingExpiredAppointment() {

        setAppointmentTime(

            now.minusMinutes(60),

            now.minusMinutes(30));

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "APPOINTMENT_TIME_EXPIRED",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // ==========================================

    // COMPLETE APPOINTMENT TESTS

    // ==========================================

    // TEST 9

    @Test

    void shouldCompleteInProgressAppointment() {

        appointment.setStatus(

            AppointmentStatus.IN_PROGRESS);

        mockSuccessfulUpdate();

        EmployeeAppointmentResponse response =

            appointmentStatusService

                .completeByEmployee(

                    APPOINTMENT_ID,

                    principal);

        assertEquals(

            AppointmentStatus.COMPLETED,

            response.getStatus());

        assertEquals(

            AppointmentStatus.COMPLETED,

            appointment.getStatus());

        verify(appointmentRepository)

            .saveAndFlush(appointment);

    }

    // TEST 10

    @Test

    void shouldNotifyCustomerWhenAppointmentCompletes() {

        appointment.setStatus(

            AppointmentStatus.IN_PROGRESS);

        mockSuccessfulUpdate();

        appointmentStatusService

            .completeByEmployee(

                APPOINTMENT_ID,

                principal);

        verify(appointmentNotificationService)

            .notifyAppointmentCompleted(appointment);

        verifyNoMoreInteractions(

            appointmentNotificationService);

    }

    // TEST 11

    @Test

    void shouldCompleteBeforeEndTime() {

        appointment.setStatus(

            AppointmentStatus.IN_PROGRESS);

        setAppointmentTime(

            now.minusMinutes(5),

            now.plusMinutes(25));

        mockSuccessfulUpdate();

        EmployeeAppointmentResponse response =

            appointmentStatusService

                .completeByEmployee(

                    APPOINTMENT_ID,

                    principal);

        assertEquals(

            AppointmentStatus.COMPLETED,

            response.getStatus());

    }

    // TEST 12

    @Test

    void shouldCompleteAfterEndTime() {

        appointment.setStatus(

            AppointmentStatus.IN_PROGRESS);

        setAppointmentTime(

            now.minusMinutes(60),

            now.minusMinutes(30));

        mockSuccessfulUpdate();

        EmployeeAppointmentResponse response =

            appointmentStatusService

                .completeByEmployee(

                    APPOINTMENT_ID,

                    principal);

        assertEquals(

            AppointmentStatus.COMPLETED,

            response.getStatus());

    }

    // TEST 13

    @Test

    void shouldRejectCompletingPendingAppointment() {

        appointment.setStatus(

            AppointmentStatus.PENDING);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .completeByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 14

    @Test

    void shouldRejectCompletingConfirmedAppointment() {

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .completeByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 15

    @Test

    void shouldRejectCompletingAppointmentTwice() {

        appointment.setStatus(

            AppointmentStatus.COMPLETED);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .completeByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // ==========================================

    // NO_SHOW TESTS

    // ==========================================

    // TEST 16

    @Test

    void shouldMarkExpiredConfirmedAppointmentAsNoShow() {

        setAppointmentTime(

            now.minusMinutes(60),

            now.minusMinutes(30));

        mockSuccessfulUpdate();

        EmployeeAppointmentResponse response =

            appointmentStatusService

                .markNoShowByEmployee(

                    APPOINTMENT_ID,

                    principal);

        assertEquals(

            AppointmentStatus.NO_SHOW,

            response.getStatus());

        assertEquals(

            AppointmentStatus.NO_SHOW,

            appointment.getStatus());

        verify(appointmentRepository)

            .saveAndFlush(appointment);

    }

 // ==========================================
 // TEST 17
 // ==========================================

 @Test
 void shouldNotifyCustomerWhenMarkedNoShow() {

     setAppointmentTime(

         now.minusMinutes(60),

         now.minusMinutes(30));

     mockSuccessfulUpdate();

     appointmentStatusService
         .markNoShowByEmployee(

             APPOINTMENT_ID,

             principal);

     verify(appointmentNotificationService)

         .notifyAppointmentNoShow(

             appointment,

             false);

     verifyNoMoreInteractions(
         appointmentNotificationService);
 }

    // TEST 18

    @Test

    void shouldRejectNoShowBeforeAppointmentEnds() {

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .markNoShowByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "APPOINTMENT_NOT_ENDED",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 19

    @Test

    void shouldRejectNoShowBeforeAppointmentStarts() {

        setAppointmentTime(

            now.plusMinutes(30),

            now.plusMinutes(60));

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .markNoShowByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "APPOINTMENT_NOT_ENDED",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 20

    @Test

    void shouldRejectNoShowForPendingAppointment() {

        appointment.setStatus(

            AppointmentStatus.PENDING);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .markNoShowByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 21

    @Test

    void shouldRejectNoShowForInProgressAppointment() {

        appointment.setStatus(

            AppointmentStatus.IN_PROGRESS);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .markNoShowByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 22

    @Test

    void shouldRejectMarkingNoShowTwice() {

        appointment.setStatus(

            AppointmentStatus.NO_SHOW);

        mockAppointmentLock();

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .markNoShowByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // ==========================================

    // ACCOUNT AND SECURITY TESTS

    // ==========================================

    // TEST 23

    @Test

    void shouldRejectNullPrincipal() {

        UnauthorizedException exception =

            assertThrows(

                UnauthorizedException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        null));

        assertEquals(

            "INVALID_AUTHENTICATED_USER",

            exception.getCode());

        verifyNoInteractions(

            userRepository,

            employeeRepository,

            appointmentRepository,

            appointmentNotificationService);

    }

    // TEST 24

    @Test

    void shouldRejectBlankPrincipalEmail() {

        UnauthorizedException exception =

            assertThrows(

                UnauthorizedException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        new AuthenticatedUserPrincipal(USER_ID, "   ", "EMPLOYEE", 0L)));

        assertEquals(

            "INVALID_AUTHENTICATED_USER",

            exception.getCode());

        verifyNoInteractions(

            userRepository,

            employeeRepository,

            appointmentRepository,

            appointmentNotificationService);

    }

    // TEST 25

    @Test

    void shouldRejectMissingUser() {

        when(userRepository.findByEmail(EMAIL))

            .thenReturn(Optional.empty());

        UnauthorizedException exception =

            assertThrows(

                UnauthorizedException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "USER_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(employeeRepository);

        verifyNoUpdateOrNotification();

    }

    // TEST 26

    @Test

    void shouldRejectInactiveAccount() {

        employeeAccount.setActive(false);

        mockCurrentUser();

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "ACCOUNT_INACTIVE",

            exception.getCode());

        verifyNoInteractions(employeeRepository);

        verifyNoUpdateOrNotification();

    }

    // TEST 27

    @Test

    void shouldRejectNonEmployeeRoles() {

        mockCurrentUser();

        for (String role : new String[] {

                "CUSTOMER",

                "BARBER_OWNER",

                "ADMIN"

        }) {

            employeeAccount.setRole(role);

            ForbiddenException exception =

                assertThrows(

                    ForbiddenException.class,

                    () -> appointmentStatusService

                        .startByEmployee(

                            APPOINTMENT_ID,

                            principal));

            assertEquals(

                "EMPLOYEE_ROLE_REQUIRED",

                exception.getCode());

        }

        verifyNoInteractions(employeeRepository);

        verifyNoUpdateOrNotification();

    }

    // TEST 28

    @Test

    void shouldRejectRequiredPasswordChange() {

        employeeAccount

            .setPasswordChangeRequired(true);

        mockCurrentUser();

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "PASSWORD_CHANGE_REQUIRED",

            exception.getCode());

        verifyNoInteractions(employeeRepository);

        verifyNoUpdateOrNotification();

    }

    // TEST 29

    @Test

    void shouldRejectUnlinkedEmployeeAccount() {

        mockCurrentUser();

        when(employeeRepository

                .findByUserIdForUpdate(USER_ID))

            .thenReturn(Optional.empty());

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "EMPLOYEE_ACCOUNT_NOT_LINKED",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 30

    @Test

    void shouldRejectInactiveEmployee() {

        employee.setActive(false);

        mockEmployeeLock();

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "EMPLOYEE_INACTIVE",

            exception.getCode());

        verify(userRepository, never())

            .findByIdForUpdate(anyLong());

        verifyNoUpdateOrNotification();

    }

    // TEST 31

    @Test

    void shouldRejectMissingLockedAccount() {

        mockEmployeeLock();

        when(userRepository

                .findByIdForUpdate(USER_ID))

            .thenReturn(Optional.empty());

        UnauthorizedException exception =

            assertThrows(

                UnauthorizedException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "USER_NOT_FOUND",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 32

    @Test

    void shouldRejectMismatchedEmployeeAccount() {

        User differentUser = new User();

        ReflectionTestUtils.setField(

            differentUser,

            "id",

            999L);

        employee.setUser(differentUser);

        mockAccountLocks();

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "EMPLOYEE_ACCOUNT_MISMATCH",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // ==========================================

    // APPOINTMENT OWNERSHIP AND ID TESTS

    // ==========================================

    // TEST 33

    @Test

    void shouldRejectNullAppointmentId() {

        mockAccountLocks();

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        null,

                        principal));

        assertEquals(

            "INVALID_APPOINTMENT_ID",

            exception.getCode());

        verifyNoInteractions(

            appointmentRepository,

            appointmentNotificationService);

    }

    // TEST 34

    @Test

    void shouldRejectZeroAppointmentId() {

        mockAccountLocks();

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        0L,

                        principal));

        assertEquals(

            "INVALID_APPOINTMENT_ID",

            exception.getCode());

        verifyNoInteractions(

            appointmentRepository,

            appointmentNotificationService);

    }

    // TEST 35

    @Test

    void shouldRejectNegativeAppointmentId() {

        mockAccountLocks();

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        -1L,

                        principal));

        assertEquals(

            "INVALID_APPOINTMENT_ID",

            exception.getCode());

        verifyNoInteractions(

            appointmentRepository,

            appointmentNotificationService);

    }

    // TEST 36

    @Test

    void shouldRejectMissingOrUnownedAppointment() {

        mockAccountLocks();

        when(appointmentRepository

                .findByIdAndEmployeeIdForUpdate(

                    APPOINTMENT_ID,

                    EMPLOYEE_ID))

            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =

            assertThrows(

                ResourceNotFoundException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "APPOINTMENT_NOT_FOUND",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 37

    @Test

    void shouldRejectAppointmentOwnershipMismatch() {

        Employee differentEmployee =

            new Employee();

        differentEmployee.setId(999L);

        appointment.setEmployee(

            differentEmployee);

        mockAppointmentLock();

        ResourceNotFoundException exception =

            assertThrows(

                ResourceNotFoundException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "APPOINTMENT_NOT_FOUND",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // ==========================================

    // LOCKING AND FRESH DATA TESTS

    // ==========================================

    // TEST 38

    @Test

    void shouldLockRecordsInCorrectOrder() {

        mockSuccessfulUpdate();

        appointmentStatusService

            .startByEmployee(

                APPOINTMENT_ID,

                principal);

        InOrder inOrder = inOrder(

            userRepository,

            employeeRepository,

            appointmentRepository,

            entityManager,

            appointmentNotificationService);

        inOrder.verify(userRepository)

            .findByEmail(EMAIL);

        inOrder.verify(employeeRepository)

            .findByUserIdForUpdate(USER_ID);

        inOrder.verify(entityManager)

            .refresh(

                employee,

                LockModeType.PESSIMISTIC_WRITE);

        inOrder.verify(userRepository)

            .findByIdForUpdate(USER_ID);

        inOrder.verify(entityManager)

            .refresh(

                employeeAccount,

                LockModeType.PESSIMISTIC_WRITE);

        inOrder.verify(appointmentRepository)

            .findByIdAndEmployeeIdForUpdate(

                APPOINTMENT_ID,

                EMPLOYEE_ID);

        inOrder.verify(entityManager)

            .refresh(

                appointment,

                LockModeType.PESSIMISTIC_WRITE);

        inOrder.verify(appointmentRepository)

            .saveAndFlush(appointment);

        inOrder.verify(appointmentNotificationService)

            .notifyAppointmentStarted(appointment);

    }

    // TEST 39

    @Test

    void shouldRejectEmployeeDeactivatedDuringLock() {

        mockEmployeeLock();

        doAnswer(invocation -> {

            employee.setActive(false);

            return null;

        }).when(entityManager)

            .refresh(

                employee,

                LockModeType.PESSIMISTIC_WRITE);

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "EMPLOYEE_INACTIVE",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 40

 // TEST 40

    @Test

    void shouldRejectAccountDeactivatedDuringLock() {

        mockAccountLocks();

        doNothing()

            .when(entityManager)

            .refresh(

                employee,

                LockModeType.PESSIMISTIC_WRITE);

        doAnswer(invocation -> {

            employeeAccount.setActive(false);

            return null;

        }).when(entityManager)

            .refresh(

                employeeAccount,

                LockModeType.PESSIMISTIC_WRITE);

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "ACCOUNT_INACTIVE",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 41

 // TEST 41

    @Test

    void shouldRejectPasswordResetDuringLock() {

        mockAccountLocks();

        doNothing()

            .when(entityManager)

            .refresh(

                employee,

                LockModeType.PESSIMISTIC_WRITE);

        doAnswer(invocation -> {

            employeeAccount

                .setPasswordChangeRequired(true);

            return null;

        }).when(entityManager)

            .refresh(

                employeeAccount,

                LockModeType.PESSIMISTIC_WRITE);

        ForbiddenException exception =

            assertThrows(

                ForbiddenException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "PASSWORD_CHANGE_REQUIRED",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // TEST 42

 // TEST 42

    @Test

    void shouldRejectAppointmentChangedDuringLock() {

        mockAppointmentLock();

        doNothing()

            .when(entityManager)

            .refresh(

                employee,

                LockModeType.PESSIMISTIC_WRITE);

        doNothing()

            .when(entityManager)

            .refresh(

                employeeAccount,

                LockModeType.PESSIMISTIC_WRITE);

        doAnswer(invocation -> {

            appointment.setStatus(

                AppointmentStatus.CANCELLED);

            return null;

        }).when(entityManager)

            .refresh(

                appointment,

                LockModeType.PESSIMISTIC_WRITE);

        ConflictException exception =

            assertThrows(

                ConflictException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "INVALID_STATUS_TRANSITION",

            exception.getCode());

        verifyNoUpdateOrNotification();

    }

    // ==========================================

    // NOTIFICATION AND DATA SAFETY TESTS

    // ==========================================

    // TEST 43

    @Test

    void shouldNotNotifyWhenAppointmentSaveFails() {

        mockAppointmentLock();

        when(appointmentRepository

                .saveAndFlush(appointment))

            .thenThrow(

                new IllegalStateException(

                    "Database error"));

        assertThrows(

            IllegalStateException.class,

            () -> appointmentStatusService

                .startByEmployee(

                    APPOINTMENT_ID,

                    principal));

        verifyNoInteractions(

            appointmentNotificationService);

    }

    // TEST 44

    @Test

    void shouldPropagateNotificationFailure() {

        mockSuccessfulUpdate();

        doThrow(

            new IllegalStateException(

                "Notification error"))

            .when(appointmentNotificationService)

            .notifyAppointmentStarted(appointment);

        IllegalStateException exception =

            assertThrows(

                IllegalStateException.class,

                () -> appointmentStatusService

                    .startByEmployee(

                        APPOINTMENT_ID,

                        principal));

        assertEquals(

            "Notification error",

            exception.getMessage());

        verify(appointmentRepository)

            .saveAndFlush(appointment);

        verify(appointmentNotificationService)

            .notifyAppointmentStarted(appointment);

    }

    // TEST 45

    @Test

    void shouldPreserveAppointmentSnapshotAfterUpdate() {

        mockSuccessfulUpdate();

        LocalDateTime originalStart =

            appointment.getStartDateTime();

        LocalDateTime originalEnd =

            appointment.getEndDateTime();

        EmployeeAppointmentResponse response =

            appointmentStatusService

                .startByEmployee(

                    APPOINTMENT_ID,

                    principal);

        assertEquals(

            APPOINTMENT_ID,

            response.getId());

        assertEquals(

            CUSTOMER_ID,

            response.getCustomerId());

        assertEquals(

            EMPLOYEE_ID,

            response.getEmployeeId());

        assertEquals(

            SHOP_ID,

            response.getShopId());

        assertEquals(

            SERVICE_ID,

            response.getServiceId());

        assertEquals(

            "Sac Kesimi",

            response.getServiceName());

        assertEquals(

            new BigDecimal("300.00"),

            response.getTotalPrice());

        assertEquals(

            30,

            response.getDurationMinutes());

        assertEquals(

            originalStart,

            response.getStartDateTime());

        assertEquals(

            originalEnd,

            response.getEndDateTime());

        assertEquals(

            "Yanlar kisa olsun",

            response.getCustomerNote());

        assertNull(

            response.getCancellationReason());

        assertEquals(

            AppointmentStatus.IN_PROGRESS,

            response.getStatus());

        verify(userRepository, never())

            .saveAndFlush(any(User.class));

        verify(employeeRepository, never())

            .saveAndFlush(any(Employee.class));

    }


    // TOKEN VERSION AND PRINCIPAL SECURITY TESTS

    @Test
    void shouldRejectNullPrincipalUserId() {
        assertInvalidPrincipal(new AuthenticatedUserPrincipal(null, EMAIL, "EMPLOYEE", 0L));
    }

    @Test
    void shouldRejectNonPositivePrincipalUserId() {
        assertInvalidPrincipal(new AuthenticatedUserPrincipal(0L, EMAIL, "EMPLOYEE", 0L));
        assertInvalidPrincipal(new AuthenticatedUserPrincipal(-1L, EMAIL, "EMPLOYEE", 0L));
    }

    private void assertInvalidPrincipal(AuthenticatedUserPrincipal invalid) {
        UnauthorizedException exception = assertThrows(UnauthorizedException.class,
            () -> appointmentStatusService.startByEmployee(APPOINTMENT_ID, invalid));
        assertEquals("INVALID_AUTHENTICATED_USER", exception.getCode());
        verifyNoInteractions(userRepository, employeeRepository, appointmentRepository,
            appointmentNotificationService);
    }

    @Test
    void shouldRejectPrincipalUserIdMismatch() {
        mockCurrentUser();
        AuthenticatedUserPrincipal invalid = new AuthenticatedUserPrincipal(999L, EMAIL, "EMPLOYEE", 0L);
        UnauthorizedException exception = assertThrows(UnauthorizedException.class,
            () -> appointmentStatusService.startByEmployee(APPOINTMENT_ID, invalid));
        assertEquals("INVALID_AUTHENTICATED_USER", exception.getCode());
        verifyNoInteractions(employeeRepository, appointmentRepository, appointmentNotificationService);
    }

    @Test
    void shouldRejectEmailChangedDuringLock() {
        mockAccountLocks();
        doNothing().when(entityManager).refresh(employee, LockModeType.PESSIMISTIC_WRITE);
        doAnswer(invocation -> {
            employeeAccount.setEmail("changed@example.com");
            return null;
        }).when(entityManager).refresh(employeeAccount, LockModeType.PESSIMISTIC_WRITE);
        UnauthorizedException exception = assertThrows(UnauthorizedException.class,
            () -> appointmentStatusService.startByEmployee(APPOINTMENT_ID, principal));
        assertEquals("INVALID_AUTHENTICATED_USER", exception.getCode());
        verifyNoInteractions(appointmentRepository, appointmentNotificationService);
    }

    @Test
    void shouldRejectStaleTokenWhenStarting() {
        mockAccountLocks();
        employeeAccount.incrementTokenVersion();
        assertStaleTokenRejected(() -> appointmentStatusService.startByEmployee(APPOINTMENT_ID, principal));
    }

    @Test
    void shouldRejectStaleTokenWhenCompleting() {
        mockAccountLocks();
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        employeeAccount.incrementTokenVersion();
        assertStaleTokenRejected(() -> appointmentStatusService.completeByEmployee(APPOINTMENT_ID, principal));
    }

    @Test
    void shouldRejectStaleTokenWhenMarkingNoShow() {
        mockAccountLocks();
        setAppointmentTime(now.minusMinutes(60), now.minusMinutes(30));
        employeeAccount.incrementTokenVersion();
        assertStaleTokenRejected(() -> appointmentStatusService.markNoShowByEmployee(APPOINTMENT_ID, principal));
    }

    @Test
    void shouldRejectTokenAfterResetAndPasswordChangeDuringLock() {
        mockAccountLocks();
        doNothing().when(entityManager).refresh(employee, LockModeType.PESSIMISTIC_WRITE);
        doAnswer(invocation -> {
            employeeAccount.incrementTokenVersion();
            employeeAccount.setPasswordChangeRequired(true);
            employeeAccount.incrementTokenVersion();
            employeeAccount.setPasswordChangeRequired(false);
            return null;
        }).when(entityManager).refresh(employeeAccount, LockModeType.PESSIMISTIC_WRITE);
        assertStaleTokenRejected(() -> appointmentStatusService.startByEmployee(APPOINTMENT_ID, principal));
        assertEquals(2L, employeeAccount.getTokenVersion());
        assertFalse(employeeAccount.isPasswordChangeRequired());
    }

    @Test
    void shouldAcceptMatchingNonZeroTokenVersion() {
        employeeAccount.incrementTokenVersion();
        principal = new AuthenticatedUserPrincipal(USER_ID, EMAIL, "EMPLOYEE", 1L);
        mockSuccessfulUpdate();
        assertEquals(AppointmentStatus.IN_PROGRESS,
            appointmentStatusService.startByEmployee(APPOINTMENT_ID, principal).getStatus());
        verify(appointmentNotificationService).notifyAppointmentStarted(appointment);
    }

    private void assertStaleTokenRejected(org.junit.jupiter.api.function.Executable action) {
        AppointmentStatus originalStatus = appointment.getStatus();
        UnauthorizedException exception = assertThrows(UnauthorizedException.class, action);
        assertEquals("TOKEN_VERSION_MISMATCH", exception.getCode());
        assertEquals(originalStatus, appointment.getStatus());
        verifyNoInteractions(appointmentRepository, appointmentNotificationService);
    }
}
