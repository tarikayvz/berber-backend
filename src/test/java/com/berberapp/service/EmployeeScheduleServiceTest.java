package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.berberapp.dto.EmployeeOwnWorkingHoursResponse;
import com.berberapp.dto.EmployeeOwnServiceResponse;
import com.berberapp.dto.EmployeeOwnLeaveResponse;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.BarberService;

import com.berberapp.enums.LeaveType;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeLeaveRepository;

import com.berberapp.security.AuthenticatedUserPrincipal;

@ExtendWith(MockitoExtension.class)
class EmployeeScheduleServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long EMPLOYEE_ID = 10L;
    private static final Long SERVICE_ID = 20L;
    private static final Long LEAVE_ID = 30L;

    private static final String EMAIL =
            "employee@test.com";

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private EmployeeWorkingHoursRepository
            workingHoursRepository;

    @Mock
    private EmployeeServiceAssignmentRepository
            assignmentRepository;

    @Mock
    private EmployeeLeaveRepository leaveRepository;

    @InjectMocks
    private EmployeeScheduleService scheduleService;

    private User user;
    private Employee employee;

    private AuthenticatedUserPrincipal principal;

    private LocalDateTime now;

    @BeforeEach
    void setUp() {

        user = mock(User.class);
        employee = mock(Employee.class);

        principal = new AuthenticatedUserPrincipal(
                USER_ID,
                EMAIL,
                "EMPLOYEE",
                0L);

        now = LocalDateTime.now(ZONE_ID);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void mockValidUserIdentity() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(user.getEmail()).thenReturn(EMAIL);
    }

    private void mockValidUser() {

        mockValidUserIdentity();

        when(user.getTokenVersion()).thenReturn(0L);

        when(user.isActive()).thenReturn(true);

        when(user.getRole()).thenReturn("EMPLOYEE");

        when(user.isPasswordChangeRequired())
                .thenReturn(false);
    }

    private void mockValidEmployee() {

        mockValidUser();

        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(employee));

        when(employee.isActive()).thenReturn(true);

        when(employee.getUser()).thenReturn(user);
    }

    private void mockValidEmployeeWithId() {

        mockValidEmployee();

        when(employee.getId()).thenReturn(EMPLOYEE_ID);
    }

    private EmployeeWorkingHours createWorkingHours(
            Long id,
            DayOfWeek day,
            boolean workingDay) {

        EmployeeWorkingHours hours =
                mock(EmployeeWorkingHours.class);

        when(hours.getId()).thenReturn(id);

        when(hours.getEmployee()).thenReturn(employee);

        when(hours.getDayOfWeek()).thenReturn(day);

        when(hours.isWorkingDay()).thenReturn(workingDay);

        when(hours.getStartTime()).thenReturn(
                workingDay
                        ? LocalTime.of(9, 0)
                        : null);

        when(hours.getEndTime()).thenReturn(
                workingDay
                        ? LocalTime.of(18, 0)
                        : null);

        return hours;
    }

    private EmployeeServiceAssignment createAssignment(
            boolean active) {

        BarberService service =
                mock(BarberService.class);

        EmployeeServiceAssignment assignment =
                mock(EmployeeServiceAssignment.class);

        when(service.getId()).thenReturn(SERVICE_ID);

        when(service.getName()).thenReturn("Sac Kesimi");

        when(service.getDescription())
                .thenReturn("Profesyonel sac kesimi");

        when(service.getPrice())
                .thenReturn(new BigDecimal("350.00"));

        when(service.getDurationMinutes()).thenReturn(30);

        when(service.isActive()).thenReturn(active);

        when(assignment.getId()).thenReturn(100L);

        when(assignment.getEmployee()).thenReturn(employee);

        when(assignment.getService()).thenReturn(service);

        when(assignment.getCreatedAt())
                .thenReturn(now.minusDays(5));

        return assignment;
    }

    private EmployeeLeave createLeave(
            LocalDateTime start,
            LocalDateTime end) {

        EmployeeLeave leave = mock(EmployeeLeave.class);

        when(leave.getId()).thenReturn(LEAVE_ID);

        when(leave.getEmployee()).thenReturn(employee);

        when(leave.getLeaveType())
                .thenReturn(LeaveType.ANNUAL_LEAVE);

        when(leave.getStartDateTime()).thenReturn(start);

        when(leave.getEndDateTime()).thenReturn(end);

        when(leave.getReason()).thenReturn("Yillik izin");

        when(leave.getCreatedAt())
                .thenReturn(now.minusDays(10));

        return leave;
    }

    private void verifyNoScheduleQueries() {

        verifyNoInteractions(
                workingHoursRepository,
                assignmentRepository,
                leaveRepository);
    }

    // ==========================================
    // SECURITY TESTS - 14
    // ==========================================

    @Test
    void shouldRejectNullPrincipal() {

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyWorkingHours(null));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoInteractions(userRepository);
        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectNullPrincipalUserId() {

        AuthenticatedUserPrincipal invalidPrincipal =
                new AuthenticatedUserPrincipal(
                        null, EMAIL, "EMPLOYEE", 0L);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyServices(
                        invalidPrincipal));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectZeroPrincipalUserId() {

        AuthenticatedUserPrincipal invalidPrincipal =
                new AuthenticatedUserPrincipal(
                        0L, EMAIL, "EMPLOYEE", 0L);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyLeaves(
                        invalidPrincipal));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectNegativePrincipalUserId() {

        AuthenticatedUserPrincipal invalidPrincipal =
                new AuthenticatedUserPrincipal(
                        -1L, EMAIL, "EMPLOYEE", 0L);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyLeaves(
                        invalidPrincipal));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectBlankPrincipalEmail() {

        AuthenticatedUserPrincipal invalidPrincipal =
                new AuthenticatedUserPrincipal(
                        USER_ID, "   ", "EMPLOYEE", 0L);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyServices(
                        invalidPrincipal));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectMissingUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyWorkingHours(
                        principal));

        assertEquals("USER_NOT_FOUND", exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectMismatchedUserId() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(999L);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyServices(principal));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectMismatchedEmail() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(user.getEmail())
                .thenReturn("different@test.com");

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyServices(principal));

        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectStaleTokenVersion() {

        mockValidUserIdentity();

        when(user.getTokenVersion()).thenReturn(1L);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> scheduleService.getMyLeaves(principal));

        assertEquals(
                "TOKEN_VERSION_MISMATCH",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectInactiveAccount() {

        mockValidUserIdentity();

        when(user.getTokenVersion()).thenReturn(0L);

        when(user.isActive()).thenReturn(false);

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> scheduleService.getMyServices(principal));

        assertEquals(
                "ACCOUNT_INACTIVE",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectNonEmployeeRole() {

        mockValidUserIdentity();

        when(user.getTokenVersion()).thenReturn(0L);

        when(user.isActive()).thenReturn(true);

        when(user.getRole()).thenReturn("CUSTOMER");

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> scheduleService.getMyLeaves(principal));

        assertEquals(
                "EMPLOYEE_ROLE_REQUIRED",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectRequiredPasswordChange() {

        mockValidUserIdentity();

        when(user.getTokenVersion()).thenReturn(0L);

        when(user.isActive()).thenReturn(true);

        when(user.getRole()).thenReturn("EMPLOYEE");

        when(user.isPasswordChangeRequired())
                .thenReturn(true);

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> scheduleService.getMyLeaves(principal));

        assertEquals(
                "PASSWORD_CHANGE_REQUIRED",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectMissingEmployeeRelationship() {

        mockValidUser();

        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> scheduleService.getMyServices(principal));

        assertEquals(
                "EMPLOYEE_ACCOUNT_NOT_LINKED",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectInactiveEmployee() {

        mockValidUser();

        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(employee));

        when(employee.isActive()).thenReturn(false);

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> scheduleService.getMyWorkingHours(
                        principal));

        assertEquals(
                "EMPLOYEE_INACTIVE",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    // ==========================================
    // WORKING HOURS TESTS - 9
    // ==========================================

    @Test
    void shouldReturnOwnWorkingHours() {

        mockValidEmployeeWithId();

        EmployeeWorkingHours hours =
                createWorkingHours(
                        1L, DayOfWeek.MONDAY, true);

        when(workingHoursRepository
                .findByEmployeeId(EMPLOYEE_ID))
                .thenReturn(List.of(hours));

        List<EmployeeOwnWorkingHoursResponse> result =
                scheduleService.getMyWorkingHours(principal);

        assertEquals(1, result.size());

        assertEquals(
                EMPLOYEE_ID,
                result.get(0).getEmployeeId());

        assertEquals(
                DayOfWeek.MONDAY,
                result.get(0).getDayOfWeek());

        assertEquals(
                LocalTime.of(9, 0),
                result.get(0).getStartTime());

        assertEquals(
                LocalTime.of(18, 0),
                result.get(0).getEndTime());

        assertTrue(result.get(0).isWorkingDay());

        verify(workingHoursRepository)
                .findByEmployeeId(EMPLOYEE_ID);
    }

    @Test
    void shouldSortWorkingHoursFromMondayToSunday() {

        mockValidEmployeeWithId();

        EmployeeWorkingHours sunday =
                createWorkingHours(
                        3L, DayOfWeek.SUNDAY, false);

        EmployeeWorkingHours monday =
                createWorkingHours(
                        1L, DayOfWeek.MONDAY, true);

        EmployeeWorkingHours friday =
                createWorkingHours(
                        2L, DayOfWeek.FRIDAY, true);

        when(workingHoursRepository
                .findByEmployeeId(EMPLOYEE_ID))
                .thenReturn(List.of(sunday, friday, monday));

        List<EmployeeOwnWorkingHoursResponse> result =
                scheduleService.getMyWorkingHours(principal);

        assertEquals(
                List.of(
                        DayOfWeek.MONDAY,
                        DayOfWeek.FRIDAY,
                        DayOfWeek.SUNDAY),
                result.stream()
                        .map(EmployeeOwnWorkingHoursResponse
                                ::getDayOfWeek)
                        .toList());
    }

    @Test
    void shouldReturnEmptyWorkingHours() {

        mockValidEmployeeWithId();

        when(workingHoursRepository
                .findByEmployeeId(EMPLOYEE_ID))
                .thenReturn(List.of());

        assertTrue(scheduleService
                .getMyWorkingHours(principal)
                .isEmpty());
    }

    @Test
    void shouldReturnNonWorkingDay() {

        mockValidEmployeeWithId();

        EmployeeWorkingHours hours =
                createWorkingHours(
                        1L, DayOfWeek.SUNDAY, false);

        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID, DayOfWeek.SUNDAY))
                .thenReturn(Optional.of(hours));

        EmployeeOwnWorkingHoursResponse result =
                scheduleService.getMyWorkingHoursByDay(
                        DayOfWeek.SUNDAY, principal);

        assertFalse(result.isWorkingDay());

        assertNull(result.getStartTime());

        assertNull(result.getEndTime());
    }

    @Test
    void shouldReturnTodayWorkingHours() {

        mockValidEmployeeWithId();

        DayOfWeek today =
                LocalDate.now(ZONE_ID).getDayOfWeek();

        EmployeeWorkingHours hours =
                createWorkingHours(1L, today, true);

        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID, today))
                .thenReturn(Optional.of(hours));

        EmployeeOwnWorkingHoursResponse result =
                scheduleService.getTodayWorkingHours(
                        principal);

        assertEquals(today, result.getDayOfWeek());

        assertTrue(result.isWorkingDay());
    }

    @Test
    void shouldRejectMissingTodayWorkingHours() {

        mockValidEmployeeWithId();

        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        eq(EMPLOYEE_ID), any(DayOfWeek.class)))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> scheduleService.getTodayWorkingHours(
                        principal));

        assertEquals(
                "WORKING_HOURS_NOT_FOUND",
                exception.getCode());
    }

    @Test
    void shouldReturnWorkingHoursByDay() {

        mockValidEmployeeWithId();

        EmployeeWorkingHours hours =
                createWorkingHours(
                        1L, DayOfWeek.WEDNESDAY, true);

        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID, DayOfWeek.WEDNESDAY))
                .thenReturn(Optional.of(hours));

        EmployeeOwnWorkingHoursResponse result =
                scheduleService.getMyWorkingHoursByDay(
                        DayOfWeek.WEDNESDAY, principal);

        assertEquals(
                DayOfWeek.WEDNESDAY,
                result.getDayOfWeek());
    }

    @Test
    void shouldRejectNullDay() {

        mockValidEmployee();

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> scheduleService.getMyWorkingHoursByDay(
                        null, principal));

        assertEquals("DAY_REQUIRED", exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectMissingWorkingHoursByDay() {

        mockValidEmployeeWithId();

        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID, DayOfWeek.FRIDAY))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> scheduleService.getMyWorkingHoursByDay(
                        DayOfWeek.FRIDAY, principal));

        assertEquals(
                "WORKING_HOURS_NOT_FOUND",
                exception.getCode());
    }

    // ==========================================
    // SERVICE ASSIGNMENT TESTS - 7
    // ==========================================

    @Test
    void shouldReturnOwnServices() {

        mockValidEmployeeWithId();

        EmployeeServiceAssignment assignment =
                createAssignment(true);

        when(assignmentRepository
                .findOwnServices(EMPLOYEE_ID))
                .thenReturn(List.of(assignment));

        List<EmployeeOwnServiceResponse> result =
                scheduleService.getMyServices(principal);

        assertEquals(1, result.size());

        EmployeeOwnServiceResponse response =
                result.get(0);

        assertEquals(100L, response.getAssignmentId());

        assertEquals(EMPLOYEE_ID, response.getEmployeeId());

        assertEquals(SERVICE_ID, response.getServiceId());

        assertEquals("Sac Kesimi", response.getServiceName());

        assertEquals(
                "Profesyonel sac kesimi",
                response.getDescription());

        assertEquals(
                new BigDecimal("350.00"),
                response.getPrice());

        assertEquals(30, response.getDurationMinutes());

        assertEquals(
                now.minusDays(5),
                response.getAssignedAt());

        assertTrue(response.isActive());

        verify(assignmentRepository)
                .findOwnServices(EMPLOYEE_ID);
    }

    @Test
    void shouldReturnInactiveAssignedService() {

        mockValidEmployeeWithId();

        EmployeeServiceAssignment assignment =
                createAssignment(false);

        when(assignmentRepository
                .findOwnServices(EMPLOYEE_ID))
                .thenReturn(List.of(assignment));

        List<EmployeeOwnServiceResponse> result =
                scheduleService.getMyServices(principal);

        assertEquals(1, result.size());

        assertFalse(result.get(0).isActive());
    }

    @Test
    void shouldReturnEmptyServices() {

        mockValidEmployeeWithId();

        when(assignmentRepository
                .findOwnServices(EMPLOYEE_ID))
                .thenReturn(List.of());

        assertTrue(scheduleService
                .getMyServices(principal)
                .isEmpty());
    }

    @Test
    void shouldReturnOwnServiceDetail() {

        mockValidEmployeeWithId();

        EmployeeServiceAssignment assignment =
                createAssignment(true);

        when(assignmentRepository.findOwnServiceById(
                EMPLOYEE_ID, SERVICE_ID))
                .thenReturn(Optional.of(assignment));

        EmployeeOwnServiceResponse result =
                scheduleService.getMyServiceById(
                        SERVICE_ID, principal);

        assertEquals(SERVICE_ID, result.getServiceId());

        assertEquals(EMPLOYEE_ID, result.getEmployeeId());

        verify(assignmentRepository)
                .findOwnServiceById(
                        EMPLOYEE_ID, SERVICE_ID);
    }

    @Test
    void shouldRejectNullServiceId() {

        mockValidEmployee();

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> scheduleService.getMyServiceById(
                        null, principal));

        assertEquals(
                "INVALID_SERVICE_ID",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectNonPositiveServiceId() {

        mockValidEmployee();

        for (Long id : List.of(0L, -1L)) {

            BadRequestException exception = assertThrows(
                    BadRequestException.class,
                    () -> scheduleService.getMyServiceById(
                            id, principal));

            assertEquals(
                    "INVALID_SERVICE_ID",
                    exception.getCode());
        }

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectUnassignedService() {

        mockValidEmployeeWithId();

        when(assignmentRepository.findOwnServiceById(
                EMPLOYEE_ID, SERVICE_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> scheduleService.getMyServiceById(
                        SERVICE_ID, principal));

        assertEquals(
                "SERVICE_NOT_FOUND",
                exception.getCode());

        verify(assignmentRepository)
                .findOwnServiceById(
                        EMPLOYEE_ID, SERVICE_ID);
    }

    // ==========================================
    // LEAVE TESTS - 14
    // ==========================================

    @Test
    void shouldReturnOwnLeaves() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.plusDays(1),
                now.plusDays(3));

        when(leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        EMPLOYEE_ID))
                .thenReturn(List.of(leave));

        List<EmployeeOwnLeaveResponse> result =
                scheduleService.getMyLeaves(principal);

        assertEquals(1, result.size());

        EmployeeOwnLeaveResponse response =
                result.get(0);

        assertEquals(LEAVE_ID, response.getId());

        assertEquals(EMPLOYEE_ID, response.getEmployeeId());

        assertEquals(
                LeaveType.ANNUAL_LEAVE,
                response.getLeaveType());

        assertEquals(
                now.plusDays(1),
                response.getStartDateTime());

        assertEquals(
                now.plusDays(3),
                response.getEndDateTime());

        assertEquals("Yillik izin", response.getReason());

        assertEquals(
                now.minusDays(10),
                response.getCreatedAt());

        assertEquals("UPCOMING", response.getStatus());
    }

    @Test
    void shouldReturnEmptyLeaves() {

        mockValidEmployeeWithId();

        when(leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        EMPLOYEE_ID))
                .thenReturn(List.of());

        assertTrue(scheduleService
                .getMyLeaves(principal)
                .isEmpty());
    }

    @Test
    void shouldReturnPastLeaveStatus() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.minusDays(5),
                now.minusDays(3));

        when(leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        EMPLOYEE_ID))
                .thenReturn(List.of(leave));

        assertEquals(
                "PAST",
                scheduleService.getMyLeaves(principal)
                        .get(0).getStatus());
    }

    @Test
    void shouldReturnCurrentLeaveStatus() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.minusDays(1),
                now.plusDays(1));

        when(leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        EMPLOYEE_ID))
                .thenReturn(List.of(leave));

        assertEquals(
                "CURRENT",
                scheduleService.getMyLeaves(principal)
                        .get(0).getStatus());
    }

    @Test
    void shouldReturnUpcomingLeaveStatus() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.plusDays(2),
                now.plusDays(4));

        when(leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        EMPLOYEE_ID))
                .thenReturn(List.of(leave));

        assertEquals(
                "UPCOMING",
                scheduleService.getMyLeaves(principal)
                        .get(0).getStatus());
    }

    @Test
    void shouldReturnAllThreeLeaveStatuses() {

        mockValidEmployeeWithId();

        EmployeeLeave past = createLeave(
                now.minusDays(5),
                now.minusDays(3));

        EmployeeLeave current = createLeave(
                now.minusDays(1),
                now.plusDays(1));

        EmployeeLeave upcoming = createLeave(
                now.plusDays(3),
                now.plusDays(5));

        when(leaveRepository
                .findByEmployeeIdOrderByStartDateTimeAsc(
                        EMPLOYEE_ID))
                .thenReturn(List.of(past, current, upcoming));

        List<EmployeeOwnLeaveResponse> result =
                scheduleService.getMyLeaves(principal);

        assertEquals(
                List.of("PAST", "CURRENT", "UPCOMING"),
                result.stream()
                        .map(EmployeeOwnLeaveResponse::getStatus)
                        .toList());
    }

    @Test
    void shouldReturnUpcomingLeaves() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.plusDays(1),
                now.plusDays(2));

        when(leaveRepository.findUpcomingLeaves(
                eq(EMPLOYEE_ID), any(LocalDateTime.class)))
                .thenReturn(List.of(leave));

        List<EmployeeOwnLeaveResponse> result =
                scheduleService.getUpcomingLeaves(principal);

        assertEquals(1, result.size());

        assertEquals("UPCOMING", result.get(0).getStatus());

        verify(leaveRepository).findUpcomingLeaves(
                eq(EMPLOYEE_ID), any(LocalDateTime.class));
    }

    @Test
    void shouldReturnEmptyUpcomingLeaves() {

        mockValidEmployeeWithId();

        when(leaveRepository.findUpcomingLeaves(
                eq(EMPLOYEE_ID), any(LocalDateTime.class)))
                .thenReturn(List.of());

        assertTrue(scheduleService
                .getUpcomingLeaves(principal)
                .isEmpty());
    }

    @Test
    void shouldReturnCurrentLeaves() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.minusDays(1),
                now.plusDays(1));

        when(leaveRepository.findCurrentLeaves(
                eq(EMPLOYEE_ID), any(LocalDateTime.class)))
                .thenReturn(List.of(leave));

        List<EmployeeOwnLeaveResponse> result =
                scheduleService.getCurrentLeaves(principal);

        assertEquals(1, result.size());

        assertEquals("CURRENT", result.get(0).getStatus());

        verify(leaveRepository).findCurrentLeaves(
                eq(EMPLOYEE_ID), any(LocalDateTime.class));
    }

    @Test
    void shouldReturnEmptyCurrentLeaves() {

        mockValidEmployeeWithId();

        when(leaveRepository.findCurrentLeaves(
                eq(EMPLOYEE_ID), any(LocalDateTime.class)))
                .thenReturn(List.of());

        assertTrue(scheduleService
                .getCurrentLeaves(principal)
                .isEmpty());
    }

    @Test
    void shouldReturnOwnLeaveDetail() {

        mockValidEmployeeWithId();

        EmployeeLeave leave = createLeave(
                now.plusDays(1),
                now.plusDays(2));

        when(leaveRepository.findByIdAndEmployeeId(
                LEAVE_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(leave));

        EmployeeOwnLeaveResponse result =
                scheduleService.getMyLeaveById(
                        LEAVE_ID, principal);

        assertEquals(LEAVE_ID, result.getId());

        assertEquals(EMPLOYEE_ID, result.getEmployeeId());

        verify(leaveRepository)
                .findByIdAndEmployeeId(
                        LEAVE_ID, EMPLOYEE_ID);
    }

    @Test
    void shouldRejectNullLeaveId() {

        mockValidEmployee();

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> scheduleService.getMyLeaveById(
                        null, principal));

        assertEquals(
                "INVALID_LEAVE_ID",
                exception.getCode());

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectNonPositiveLeaveId() {

        mockValidEmployee();

        for (Long id : List.of(0L, -1L)) {

            BadRequestException exception = assertThrows(
                    BadRequestException.class,
                    () -> scheduleService.getMyLeaveById(
                            id, principal));

            assertEquals(
                    "INVALID_LEAVE_ID",
                    exception.getCode());
        }

        verifyNoScheduleQueries();
    }

    @Test
    void shouldRejectLeaveNotBelongingToEmployee() {

        mockValidEmployeeWithId();

        when(leaveRepository.findByIdAndEmployeeId(
                LEAVE_ID, EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> scheduleService.getMyLeaveById(
                        LEAVE_ID, principal));

        assertEquals(
                "LEAVE_NOT_FOUND",
                exception.getCode());

        verify(leaveRepository)
                .findByIdAndEmployeeId(
                        LEAVE_ID, EMPLOYEE_ID);
    }

    // ==========================================
    // LEAVE TIME BOUNDARY TESTS - 6
    // ==========================================

    @Test
    void shouldReturnCurrentWhenLeaveStartsExactlyNow() {

        when(employee.getId()).thenReturn(EMPLOYEE_ID);

        EmployeeLeave leave = createLeave(
                now,
                now.plusHours(1));

        EmployeeOwnLeaveResponse response =
                new EmployeeOwnLeaveResponse(leave, now);

        assertEquals("CURRENT", response.getStatus());
    }

    @Test
    void shouldReturnPastWhenLeaveEndsExactlyNow() {

        when(employee.getId()).thenReturn(EMPLOYEE_ID);

        EmployeeLeave leave = createLeave(
                now.minusHours(1),
                now);

        EmployeeOwnLeaveResponse response =
                new EmployeeOwnLeaveResponse(leave, now);

        assertEquals("PAST", response.getStatus());
    }

    @Test
    void shouldReturnUpcomingOneNanosecondBeforeStart() {

        when(employee.getId()).thenReturn(EMPLOYEE_ID);

        EmployeeLeave leave = createLeave(
                now.plusNanos(1),
                now.plusHours(1));

        EmployeeOwnLeaveResponse response =
                new EmployeeOwnLeaveResponse(leave, now);

        assertEquals("UPCOMING", response.getStatus());
    }

    @Test
    void shouldReturnCurrentOneNanosecondBeforeEnd() {

        when(employee.getId()).thenReturn(EMPLOYEE_ID);

        EmployeeLeave leave = createLeave(
                now.minusHours(1),
                now.plusNanos(1));

        EmployeeOwnLeaveResponse response =
                new EmployeeOwnLeaveResponse(leave, now);

        assertEquals("CURRENT", response.getStatus());
    }

    @Test
    void shouldReturnPastOneNanosecondAfterEnd() {

        when(employee.getId()).thenReturn(EMPLOYEE_ID);

        EmployeeLeave leave = createLeave(
                now.minusHours(1),
                now.minusNanos(1));

        EmployeeOwnLeaveResponse response =
                new EmployeeOwnLeaveResponse(leave, now);

        assertEquals("PAST", response.getStatus());
    }

    @Test
    void shouldReturnCurrentOneNanosecondAfterStart() {

        when(employee.getId()).thenReturn(EMPLOYEE_ID);

        EmployeeLeave leave = createLeave(
                now.minusNanos(1),
                now.plusHours(1));

        EmployeeOwnLeaveResponse response =
                new EmployeeOwnLeaveResponse(leave, now);

        assertEquals("CURRENT", response.getStatus());
    }
}