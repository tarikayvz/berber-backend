package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.EnumSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;

import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.berberapp.dto.EmployeeServiceAssignmentResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeServiceAssignmentServiceTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long OWNER_ID = 1L;

    private static final Long SHOP_ID = 5L;

    private static final Long EMPLOYEE_ID = 10L;

    private static final Long SERVICE_ID = 20L;

    private static final Long ASSIGNMENT_ID = 100L;

    private static final String OWNER_EMAIL =
        "owner@test.com";

    private static final String EMPLOYEE_NAME =
        "Mehmet Yilmaz";

    private static final String SERVICE_NAME =
        "Sac Kesimi";

    private static final BigDecimal PRICE =
        new BigDecimal("350.00");

    private static final Integer DURATION_MINUTES = 30;

    // ==========================================
    // MOCKS
    // ==========================================

    @Mock
    private EmployeeServiceAssignmentRepository
        assignmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private BarberServiceRepository
        barberServiceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private EmployeeNotificationService
        employeeNotificationService;

    @Mock
    private User owner;

    @Mock
    private BarberShop barberShop;

    @Mock
    private Employee employee;

    @Mock
    private BarberService barberService;

    @Mock
    private EmployeeServiceAssignment existingAssignment;

    @InjectMocks
    private EmployeeServiceAssignmentService
        employeeServiceAssignmentService;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        // Owner

        when(owner.getId())
            .thenReturn(OWNER_ID);

        when(owner.getRole())
            .thenReturn("BARBER_OWNER");

        when(userRepository.findByEmail(OWNER_EMAIL))
            .thenReturn(Optional.of(owner));

        // Barber shop

        when(barberShop.getId())
            .thenReturn(SHOP_ID);

        // Employee

        when(employee.getId())
            .thenReturn(EMPLOYEE_ID);

        when(employee.getName())
            .thenReturn(EMPLOYEE_NAME);

        when(employee.isActive())
            .thenReturn(true);

        when(employee.getBarberShop())
            .thenReturn(barberShop);

        // Barber service

        when(barberService.getId())
            .thenReturn(SERVICE_ID);

        when(barberService.getName())
            .thenReturn(SERVICE_NAME);

        when(barberService.getPrice())
            .thenReturn(PRICE);

        when(barberService.getDurationMinutes())
            .thenReturn(DURATION_MINUTES);

        when(barberService.isActive())
            .thenReturn(true);

        when(barberService.getBarberShop())
            .thenReturn(barberShop);

        // Employee repository

        when(employeeRepository
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(employee));

        when(employeeRepository
            .findByIdAndBarberShopOwnerId(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(employee));

        // Barber service repository

        when(barberServiceRepository
            .findOwnedServiceForUpdate(
                SERVICE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(barberService));

        when(barberServiceRepository
            .findByIdAndBarberShopOwnerId(
                SERVICE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(barberService));

        // Existing assignment

        when(existingAssignment.getId())
            .thenReturn(ASSIGNMENT_ID);

        when(existingAssignment.getEmployee())
            .thenReturn(employee);

        when(existingAssignment.getService())
            .thenReturn(barberService);

        when(existingAssignment.getCreatedAt())
            .thenReturn(
                LocalDateTime.of(2026, 1, 1, 10, 0));

        // Assignment repository

        when(assignmentRepository
            .existsByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID))
            .thenReturn(false);

        when(assignmentRepository
            .findByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID))
            .thenReturn(Optional.of(existingAssignment));

        when(assignmentRepository.saveAndFlush(
                any(EmployeeServiceAssignment.class)))
            .thenReturn(existingAssignment);

        when(assignmentRepository
            .findByEmployeeId(EMPLOYEE_ID))
            .thenReturn(List.of(existingAssignment));

        when(assignmentRepository
            .findByServiceId(SERVICE_ID))
            .thenReturn(List.of(existingAssignment));

        // Appointment repository

        when(appointmentRepository
            .findActiveFutureAppointmentsByEmployeeAndService(
                eq(EMPLOYEE_ID),
                eq(SERVICE_ID),
                any(LocalDateTime.class),
                anyList(),
                eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of());

        // Notifications

        when(employeeNotificationService
            .notifyServiceAssigned(employee, barberService))
            .thenReturn(true);

        when(employeeNotificationService
            .notifyServiceRemoved(employee, barberService))
            .thenReturn(true);
    }

    // ==========================================
    // HELPER: ASSIGN SERVICE
    // ==========================================

    private EmployeeServiceAssignmentResponse assign() {

        return employeeServiceAssignmentService
            .assignService(
                EMPLOYEE_ID,
                SERVICE_ID,
                OWNER_EMAIL);
    }

    // ==========================================
    // HELPER: REMOVE SERVICE
    // ==========================================

    private void remove() {

        employeeServiceAssignmentService
            .removeService(
                EMPLOYEE_ID,
                SERVICE_ID,
                OWNER_EMAIL);
    }

    // ==========================================
    // HELPER: EXECUTE OPERATION
    // ==========================================

    private void execute(
            boolean assignOperation,
            Long employeeId,
            Long serviceId) {

        if (assignOperation) {

            employeeServiceAssignmentService
                .assignService(
                    employeeId,
                    serviceId,
                    OWNER_EMAIL);

        } else {

            employeeServiceAssignmentService
                .removeService(
                    employeeId,
                    serviceId,
                    OWNER_EMAIL);
        }
    }

    private void execute(boolean assignOperation) {

        execute(
            assignOperation,
            EMPLOYEE_ID,
            SERVICE_ID);
    }

    // ==========================================
    // HELPER: VERIFY NO WRITE
    // ==========================================

    private void verifyNoWrite() {

        verify(assignmentRepository, never())
            .saveAndFlush(
                any(EmployeeServiceAssignment.class));

        verify(assignmentRepository, never())
            .delete(
                any(EmployeeServiceAssignment.class));

        verify(assignmentRepository, never())
            .flush();

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // HELPER: DIFFERENT SHOP
    // ==========================================

    private void mockDifferentShop() {

        BarberShop anotherShop =
            mock(BarberShop.class);

        when(anotherShop.getId())
            .thenReturn(999L);

        when(barberService.getBarberShop())
            .thenReturn(anotherShop);
    }

    // ==========================================
    // TEST 1-12: INVALID IDS
    // ==========================================

    @ParameterizedTest
    @CsvSource(
        nullValues = "NULL",
        value = {

            "true, NULL, 20, INVALID_EMPLOYEE_ID",
            "true, 0, 20, INVALID_EMPLOYEE_ID",
            "true, -1, 20, INVALID_EMPLOYEE_ID",

            "true, 10, NULL, INVALID_SERVICE_ID",
            "true, 10, 0, INVALID_SERVICE_ID",
            "true, 10, -1, INVALID_SERVICE_ID",

            "false, NULL, 20, INVALID_EMPLOYEE_ID",
            "false, 0, 20, INVALID_EMPLOYEE_ID",
            "false, -1, 20, INVALID_EMPLOYEE_ID",

            "false, 10, NULL, INVALID_SERVICE_ID",
            "false, 10, 0, INVALID_SERVICE_ID",
            "false, 10, -1, INVALID_SERVICE_ID"
        }
    )
    void shouldRejectInvalidIds(

            boolean assignOperation,

            Long employeeId,

            Long serviceId,

            String expectedCode) {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> execute(
                    assignOperation,
                    employeeId,
                    serviceId));

        assertEquals(
            expectedCode,
            exception.getCode());

        verifyNoInteractions(

            userRepository,

            employeeRepository,

            barberServiceRepository,

            appointmentRepository,

            assignmentRepository,

            employeeNotificationService);
    }

    // ==========================================
    // TEST 13-18: INVALID OWNER ROLE
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "true, CUSTOMER",
        "true, EMPLOYEE",
        "true, ADMIN",

        "false, CUSTOMER",
        "false, EMPLOYEE",
        "false, ADMIN"
    })
    void shouldRejectInvalidOwnerRole(

            boolean assignOperation,

            String role) {

        when(owner.getRole())
            .thenReturn(role);

        ForbiddenException exception =
            assertThrows(

                ForbiddenException.class,

                () -> execute(assignOperation));

        assertEquals(

            "OWNER_ROLE_REQUIRED",

            exception.getCode());

        verifyNoInteractions(

            employeeRepository,

            barberServiceRepository,

            appointmentRepository,

            assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 19-20: OWNER NOT FOUND
    // ==========================================

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectUnknownOwner(
            boolean assignOperation) {

        when(userRepository.findByEmail(OWNER_EMAIL))
            .thenReturn(Optional.empty());

        UnauthorizedException exception =
            assertThrows(

                UnauthorizedException.class,

                () -> execute(assignOperation));

        assertEquals(

            "USER_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(

            employeeRepository,

            barberServiceRepository,

            appointmentRepository,

            assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 21-22: EMPLOYEE NOT OWNED
    // ==========================================

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectEmployeeNotOwnedByCurrentOwner(
            boolean assignOperation) {

        when(employeeRepository
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> execute(assignOperation));

        assertEquals(

            "EMPLOYEE_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(

            barberServiceRepository,

            appointmentRepository,

            assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 23-24: SERVICE NOT OWNED
    // ==========================================

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectServiceNotOwnedByCurrentOwner(
            boolean assignOperation) {

        when(barberServiceRepository
            .findOwnedServiceForUpdate(
                SERVICE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> execute(assignOperation));

        assertEquals(

            "SERVICE_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(

            appointmentRepository,

            assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 25-26: DIFFERENT BARBER SHOPS
    // ==========================================

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectDifferentBarberShops(
            boolean assignOperation) {

        mockDifferentShop();

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> execute(assignOperation));

        assertEquals(

            "DIFFERENT_BARBER_SHOPS",

            exception.getCode());

        verifyNoInteractions(

            appointmentRepository,

            assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 27: INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldRejectAssigningServiceToInactiveEmployee() {

        when(employee.isActive())
            .thenReturn(false);

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                this::assign);

        assertEquals(

            "EMPLOYEE_INACTIVE",

            exception.getCode());

        verifyNoInteractions(assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 28: INACTIVE SERVICE
    // ==========================================

    @Test
    void shouldRejectAssigningInactiveService() {

        when(barberService.isActive())
            .thenReturn(false);

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                this::assign);

        assertEquals(

            "SERVICE_INACTIVE",

            exception.getCode());

        verifyNoInteractions(assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 29: DUPLICATE ASSIGNMENT
    // ==========================================

    @Test
    void shouldRejectDuplicateAssignment() {

        when(assignmentRepository
            .existsByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID))
            .thenReturn(true);

        ConflictException exception =
            assertThrows(

                ConflictException.class,

                this::assign);

        assertEquals(

            "ASSIGNMENT_ALREADY_EXISTS",

            exception.getCode());

        verify(assignmentRepository)
            .existsByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 30: ASSIGNMENT NOT FOUND
    // ==========================================

    @Test
    void shouldRejectRemovingMissingAssignment() {

        when(assignmentRepository
            .findByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID))
            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                this::remove);

        assertEquals(

            "ASSIGNMENT_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(appointmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 31-33: BLOCKING APPOINTMENTS
    // ==========================================

    @ParameterizedTest
    @EnumSource(
        value = AppointmentStatus.class,
        names = {
            "PENDING",
            "CONFIRMED",
            "IN_PROGRESS"
        }
    )
    void shouldRejectRemovalWithActiveAppointment(
            AppointmentStatus status) {

        Appointment appointment =
            mock(Appointment.class);

        when(appointment.getStatus())
            .thenReturn(status);

        when(appointmentRepository
            .findActiveFutureAppointmentsByEmployeeAndService(
                eq(EMPLOYEE_ID),
                eq(SERVICE_ID),
                any(LocalDateTime.class),
                anyList(),
                eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of(appointment));

        ConflictException exception =
            assertThrows(

                ConflictException.class,

                this::remove);

        assertEquals(

            "ACTIVE_APPOINTMENTS_EXIST",

            exception.getCode());

        verify(appointmentRepository)
            .findActiveFutureAppointmentsByEmployeeAndService(

                eq(EMPLOYEE_ID),

                eq(SERVICE_ID),

                any(LocalDateTime.class),

                argThat(statuses ->

                    statuses.size() == 3

                    && statuses.contains(
                        AppointmentStatus.PENDING)

                    && statuses.contains(
                        AppointmentStatus.CONFIRMED)

                    && statuses.contains(
                        AppointmentStatus.IN_PROGRESS)),

                eq(AppointmentStatus.IN_PROGRESS));

        verifyNoWrite();
    }

    // ==========================================
    // TEST 34: SUCCESSFUL ASSIGNMENT
    // ==========================================

    @Test
    void shouldAssignServiceAndNotifyEmployee() {

        EmployeeServiceAssignmentResponse response =
            assign();

        assertNotNull(response);

        assertEquals(

            ASSIGNMENT_ID,

            response.getId());

        assertEquals(

            EMPLOYEE_ID,

            response.getEmployeeId());

        assertEquals(

            SERVICE_ID,

            response.getServiceId());

        assertEquals(

            EMPLOYEE_NAME,

            response.getEmployeeName());

        assertEquals(

            SERVICE_NAME,

            response.getServiceName());

        assertEquals(

            PRICE,

            response.getPrice());

        assertEquals(

            DURATION_MINUTES,

            response.getDurationMinutes());

        InOrder order = inOrder(

            userRepository,

            employeeRepository,

            barberServiceRepository,

            assignmentRepository,

            employeeNotificationService);

        order.verify(userRepository)
            .findByEmail(OWNER_EMAIL);

        order.verify(employeeRepository)
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID);

        order.verify(barberServiceRepository)
            .findOwnedServiceForUpdate(
                SERVICE_ID,
                OWNER_ID);

        order.verify(assignmentRepository)
            .existsByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID);

        order.verify(assignmentRepository)
            .saveAndFlush(

                argThat(assignment ->

                    assignment.getEmployee() == employee

                    && assignment.getService()
                        == barberService));

        order.verify(employeeNotificationService)
            .notifyServiceAssigned(
                employee,
                barberService);

        verifyNoInteractions(appointmentRepository);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 35: SUCCESSFUL REMOVAL
    // ==========================================

    @Test
    void shouldRemoveServiceAndNotifyEmployee() {

        assertDoesNotThrow(this::remove);

        InOrder order = inOrder(

            userRepository,

            employeeRepository,

            barberServiceRepository,

            assignmentRepository,

            appointmentRepository,

            employeeNotificationService);

        order.verify(userRepository)
            .findByEmail(OWNER_EMAIL);

        order.verify(employeeRepository)
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID);

        order.verify(barberServiceRepository)
            .findOwnedServiceForUpdate(
                SERVICE_ID,
                OWNER_ID);

        order.verify(assignmentRepository)
            .findByEmployeeIdAndServiceId(
                EMPLOYEE_ID,
                SERVICE_ID);

        order.verify(appointmentRepository)
            .findActiveFutureAppointmentsByEmployeeAndService(

                eq(EMPLOYEE_ID),

                eq(SERVICE_ID),

                any(LocalDateTime.class),

                anyList(),

                eq(AppointmentStatus.IN_PROGRESS));

        order.verify(assignmentRepository)
            .delete(existingAssignment);

        order.verify(assignmentRepository)
            .flush();

        order.verify(employeeNotificationService)
            .notifyServiceRemoved(
                employee,
                barberService);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 36-38: REMOVE INACTIVE ASSIGNMENTS
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "false, true",

        "true, false",

        "false, false"
    })
    void shouldAllowRemovingInactiveAssignments(

            boolean employeeActive,

            boolean serviceActive) {

        when(employee.isActive())
            .thenReturn(employeeActive);

        when(barberService.isActive())
            .thenReturn(serviceActive);

        assertDoesNotThrow(this::remove);

        verify(assignmentRepository)
            .delete(existingAssignment);

        verify(assignmentRepository)
            .flush();

        verify(employeeNotificationService)
            .notifyServiceRemoved(
                employee,
                barberService);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 39: GET EMPLOYEE SERVICES
    // ==========================================

    @Test
    void shouldReturnEmployeeServices() {

        List<EmployeeServiceAssignmentResponse> response =
            employeeServiceAssignmentService
                .getEmployeeServices(
                    EMPLOYEE_ID,
                    OWNER_EMAIL);

        assertNotNull(response);

        assertEquals(1, response.size());

        assertEquals(

            ASSIGNMENT_ID,

            response.get(0).getId());

        assertEquals(

            SERVICE_ID,

            response.get(0).getServiceId());

        assertEquals(

            SERVICE_NAME,

            response.get(0).getServiceName());

        verify(employeeRepository)
            .findByIdAndBarberShopOwnerId(
                EMPLOYEE_ID,
                OWNER_ID);

        verify(assignmentRepository)
            .findByEmployeeId(EMPLOYEE_ID);

        verify(employeeRepository, never())
            .findOwnedEmployeeForUpdate(
                anyLong(),
                anyLong());

        verifyNoInteractions(appointmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 40: EMPTY EMPLOYEE SERVICES
    // ==========================================

    @Test
    void shouldReturnEmptyEmployeeServices() {

        when(assignmentRepository
            .findByEmployeeId(EMPLOYEE_ID))
            .thenReturn(List.of());

        List<EmployeeServiceAssignmentResponse> response =
            employeeServiceAssignmentService
                .getEmployeeServices(
                    EMPLOYEE_ID,
                    OWNER_EMAIL);

        assertNotNull(response);

        assertTrue(response.isEmpty());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 41: GET SERVICE EMPLOYEES
    // ==========================================

    @Test
    void shouldReturnServiceEmployees() {

        List<EmployeeServiceAssignmentResponse> response =
            employeeServiceAssignmentService
                .getServiceEmployees(
                    SERVICE_ID,
                    OWNER_EMAIL);

        assertNotNull(response);

        assertEquals(1, response.size());

        assertEquals(

            EMPLOYEE_ID,

            response.get(0).getEmployeeId());

        assertEquals(

            EMPLOYEE_NAME,

            response.get(0).getEmployeeName());

        verify(barberServiceRepository)
            .findByIdAndBarberShopOwnerId(
                SERVICE_ID,
                OWNER_ID);

        verify(assignmentRepository)
            .findByServiceId(SERVICE_ID);

        verify(barberServiceRepository, never())
            .findOwnedServiceForUpdate(
                anyLong(),
                anyLong());

        verifyNoInteractions(appointmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 42: EMPTY SERVICE EMPLOYEES
    // ==========================================

    @Test
    void shouldReturnEmptyServiceEmployees() {

        when(assignmentRepository
            .findByServiceId(SERVICE_ID))
            .thenReturn(List.of());

        List<EmployeeServiceAssignmentResponse> response =
            employeeServiceAssignmentService
                .getServiceEmployees(
                    SERVICE_ID,
                    OWNER_EMAIL);

        assertNotNull(response);

        assertTrue(response.isEmpty());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 43: READ EMPLOYEE NOT OWNED
    // ==========================================

    @Test
    void shouldRejectReadingAnotherOwnersEmployeeServices() {

        when(employeeRepository
            .findByIdAndBarberShopOwnerId(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> employeeServiceAssignmentService
                    .getEmployeeServices(
                        EMPLOYEE_ID,
                        OWNER_EMAIL));

        assertEquals(

            "EMPLOYEE_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 44: READ SERVICE NOT OWNED
    // ==========================================

    @Test
    void shouldRejectReadingAnotherOwnersServiceEmployees() {

        when(barberServiceRepository
            .findByIdAndBarberShopOwnerId(
                SERVICE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> employeeServiceAssignmentService
                    .getServiceEmployees(
                        SERVICE_ID,
                        OWNER_EMAIL));

        assertEquals(

            "SERVICE_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(assignmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 45: SAVE FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenAssignmentSaveFails() {

        RuntimeException expected =
            new RuntimeException("Database error");

        when(assignmentRepository.saveAndFlush(
                any(EmployeeServiceAssignment.class)))
            .thenThrow(expected);

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                this::assign);

        assertSame(expected, actual);

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 46: DELETE FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenAssignmentDeleteFails() {

        RuntimeException expected =
            new RuntimeException("Database error");

        doThrow(expected)

            .when(assignmentRepository)

            .delete(existingAssignment);

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                this::remove);

        assertSame(expected, actual);

        verify(assignmentRepository, never())
            .flush();

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 47: FLUSH FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenRemovalFlushFails() {

        RuntimeException expected =
            new RuntimeException("Database error");

        doThrow(expected)

            .when(assignmentRepository)

            .flush();

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                this::remove);

        assertSame(expected, actual);

        verify(assignmentRepository)
            .delete(existingAssignment);

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 48: ASSIGN NOTIFICATION FAILURE
    // ==========================================

    @Test
    void shouldPropagateAssignmentNotificationFailure() {

        RuntimeException expected =
            new RuntimeException("Notification error");

        when(employeeNotificationService
            .notifyServiceAssigned(
                employee,
                barberService))
            .thenThrow(expected);

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                this::assign);

        assertSame(expected, actual);

        InOrder order = inOrder(

            assignmentRepository,

            employeeNotificationService);

        order.verify(assignmentRepository)
            .saveAndFlush(
                any(EmployeeServiceAssignment.class));

        order.verify(employeeNotificationService)
            .notifyServiceAssigned(
                employee,
                barberService);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 49: REMOVE NOTIFICATION FAILURE
    // ==========================================

    @Test
    void shouldPropagateRemovalNotificationFailure() {

        RuntimeException expected =
            new RuntimeException("Notification error");

        when(employeeNotificationService
            .notifyServiceRemoved(
                employee,
                barberService))
            .thenThrow(expected);

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                this::remove);

        assertSame(expected, actual);

        InOrder order = inOrder(

            assignmentRepository,

            employeeNotificationService);

        order.verify(assignmentRepository)
            .delete(existingAssignment);

        order.verify(assignmentRepository)
            .flush();

        order.verify(employeeNotificationService)
            .notifyServiceRemoved(
                employee,
                barberService);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 50: NOTIFICATION SKIPPED
    // ==========================================

    @Test
    void shouldCompleteAssignmentWhenNotificationIsSkipped() {

        when(employeeNotificationService
            .notifyServiceAssigned(
                employee,
                barberService))
            .thenReturn(false);

        EmployeeServiceAssignmentResponse response =
            assign();

        assertNotNull(response);

        assertEquals(

            ASSIGNMENT_ID,

            response.getId());

        verify(assignmentRepository)
            .saveAndFlush(
                any(EmployeeServiceAssignment.class));

        verify(employeeNotificationService)
            .notifyServiceAssigned(
                employee,
                barberService);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }
}