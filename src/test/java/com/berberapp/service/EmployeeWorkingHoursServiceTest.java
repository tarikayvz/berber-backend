package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;

import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.berberapp.dto.EmployeeWorkingHoursRequest;
import com.berberapp.dto.EmployeeWorkingHoursResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeWorkingHoursServiceTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long OWNER_ID = 1L;

    private static final Long EMPLOYEE_ID = 10L;

    private static final String OWNER_EMAIL =
        "owner@test.com";

    private static final LocalTime START_TIME =
        LocalTime.of(9, 0);

    private static final LocalTime END_TIME =
        LocalTime.of(18, 0);

    private static final DayOfWeek MONDAY =
        DayOfWeek.MONDAY;

    // ==========================================
    // MOCKS
    // ==========================================

    @Mock
    private EmployeeWorkingHoursRepository
        workingHoursRepository;

    @Mock
    private EmployeeRepository employeeRepository;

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
    private Employee employee;

    @InjectMocks
    private EmployeeWorkingHoursService
        employeeWorkingHoursService;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        when(owner.getId())
            .thenReturn(OWNER_ID);

        when(owner.getRole())
            .thenReturn("BARBER_OWNER");

        when(employee.getId())
            .thenReturn(EMPLOYEE_ID);

        when(employee.getName())
            .thenReturn("Mehmet Yilmaz");

        when(employee.isActive())
            .thenReturn(true);

        when(userRepository.findByEmail(OWNER_EMAIL))
            .thenReturn(Optional.of(owner));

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

        when(appointmentRepository
            .findActiveFutureAppointments(

                eq(EMPLOYEE_ID),

                any(LocalDateTime.class),

                anyList(),

                eq(AppointmentStatus.IN_PROGRESS)))

            .thenReturn(List.of());

        when(workingHoursRepository
            .findByEmployeeIdAndDayOfWeek(

                eq(EMPLOYEE_ID),

                any(DayOfWeek.class)))

            .thenReturn(Optional.empty());

        when(workingHoursRepository
            .save(any(EmployeeWorkingHours.class)))

            .thenAnswer(invocation ->
                invocation.getArgument(0));
    }

    // ==========================================
    // HELPER: CREATE REQUEST
    // ==========================================

    private EmployeeWorkingHoursRequest createRequest(

            DayOfWeek day,

            Boolean workingDay,

            LocalTime start,

            LocalTime end) {

        EmployeeWorkingHoursRequest request =
            mock(EmployeeWorkingHoursRequest.class);

        when(request.getDayOfWeek())
            .thenReturn(day);

        when(request.getWorkingDay())
            .thenReturn(workingDay);

        when(request.getStartTime())
            .thenReturn(start);

        when(request.getEndTime())
            .thenReturn(end);

        return request;
    }

    private EmployeeWorkingHoursRequest validRequest() {

        return createRequest(

            MONDAY,

            true,

            START_TIME,

            END_TIME);
    }

    // ==========================================
    // HELPER: CREATE EXISTING ENTITY
    // ==========================================

    private EmployeeWorkingHours createWorkingHours(

            DayOfWeek day,

            boolean workingDay,

            LocalTime start,

            LocalTime end) {

        EmployeeWorkingHours hours =
            new EmployeeWorkingHours();

        hours.setEmployee(employee);

        hours.setDayOfWeek(day);

        hours.setWorkingDay(workingDay);

        hours.setStartTime(start);

        hours.setEndTime(end);

        return hours;
    }

    private EmployeeWorkingHours existingMonday() {

        EmployeeWorkingHours hours =
            createWorkingHours(

                MONDAY,

                true,

                START_TIME,

                END_TIME);

        when(workingHoursRepository
            .findByEmployeeIdAndDayOfWeek(

                EMPLOYEE_ID,

                MONDAY))

            .thenReturn(Optional.of(hours));

        return hours;
    }

    // ==========================================
    // HELPER: WEEKLY REQUEST
    // ==========================================

    private List<EmployeeWorkingHoursRequest>
            weeklyRequests() {

        List<EmployeeWorkingHoursRequest> requests =
            new ArrayList<>();

        for (DayOfWeek day : DayOfWeek.values()) {

            requests.add(

                createRequest(

                    day,

                    true,

                    START_TIME,

                    END_TIME));
        }

        return requests;
    }

    private void mockExistingWeek() {

        for (DayOfWeek day : DayOfWeek.values()) {

            EmployeeWorkingHours hours =
                createWorkingHours(

                    day,

                    true,

                    START_TIME,

                    END_TIME);

            when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(

                    EMPLOYEE_ID,

                    day))

                .thenReturn(Optional.of(hours));
        }
    }

    // ==========================================
    // HELPER: APPOINTMENT
    // ==========================================

    private Appointment createAppointment(

            DayOfWeek day,

            LocalTime start,

            LocalTime end) {

        // 7 Aralik 2026 Pazartesi.

        LocalDateTime base =
            LocalDateTime.of(2026, 12, 7, 0, 0)

                .plusDays(day.getValue() - 1L);

        Appointment appointment =
            mock(Appointment.class);

        when(appointment.getId())
            .thenReturn(100L);

        when(appointment.getStartDateTime())
            .thenReturn(

                base.toLocalDate().atTime(start));

        when(appointment.getEndDateTime())
            .thenReturn(

                base.toLocalDate().atTime(end));

        return appointment;
    }

    private void mockAppointments(
            Appointment... appointments) {

        when(appointmentRepository
            .findActiveFutureAppointments(

                eq(EMPLOYEE_ID),

                any(LocalDateTime.class),

                anyList(),

                eq(AppointmentStatus.IN_PROGRESS)))

            .thenReturn(Arrays.asList(appointments));
    }

    // ==========================================
    // HELPER: SERVICE CALLS
    // ==========================================

    private EmployeeWorkingHoursResponse save(
            EmployeeWorkingHoursRequest request) {

        return employeeWorkingHoursService
            .saveWorkingHours(

                EMPLOYEE_ID,

                request,

                OWNER_EMAIL);
    }

    private List<EmployeeWorkingHoursResponse>
            saveWeek(
                List<EmployeeWorkingHoursRequest>
                    requests) {

        return employeeWorkingHoursService
            .saveWeeklySchedule(

                EMPLOYEE_ID,

                requests,

                OWNER_EMAIL);
    }

    // ==========================================
    // HELPER: NO WRITE
    // ==========================================

    private void verifyNoWrite() {

        verify(workingHoursRepository, never())
            .save(any(EmployeeWorkingHours.class));

        verify(workingHoursRepository, never())
            .flush();

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // HELPER: WEEKLY NOTIFICATION
    // ==========================================

    private void verifyWeeklyNotification() {

        verify(workingHoursRepository, times(7))
            .save(any(EmployeeWorkingHours.class));

        verify(workingHoursRepository, times(1))
            .flush();

        verify(employeeNotificationService, times(1))
            .notifyWeeklyScheduleUpdated(employee);

        verify(employeeNotificationService, never())
            .notifyWorkingHoursUpdated(any());

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 1-7: CREATE FOR ALL DAYS
    // ==========================================

    @ParameterizedTest
    @EnumSource(DayOfWeek.class)
    void shouldCreateWorkingHoursForEveryDay(
            DayOfWeek day) {

        EmployeeWorkingHoursResponse response =
            save(

                createRequest(

                    day,

                    true,

                    START_TIME,

                    END_TIME));

        assertNotNull(response);

        assertEquals(
            day,
            response.getDayOfWeek());

        assertEquals(
            START_TIME,
            response.getStartTime());

        assertEquals(
            END_TIME,
            response.getEndTime());

        verify(employeeRepository)
            .findOwnedEmployeeForUpdate(

                EMPLOYEE_ID,

                OWNER_ID);

        InOrder order = inOrder(

            workingHoursRepository,

            employeeNotificationService);

        order.verify(workingHoursRepository)
            .save(any(EmployeeWorkingHours.class));

        order.verify(workingHoursRepository)
            .flush();

        order.verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(

                argThat(hours ->

                    hours.getEmployee() == employee

                    && hours.getDayOfWeek() == day

                    && hours.isWorkingDay()

                    && START_TIME.equals(
                        hours.getStartTime())

                    && END_TIME.equals(
                        hours.getEndTime())));

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 8: CREATE DAY OFF
    // ==========================================

    @Test
    void shouldCreateDayOffAndClearTimes() {

        EmployeeWorkingHoursResponse response =
            save(

                createRequest(

                    MONDAY,

                    false,

                    START_TIME,

                    END_TIME));

        assertNull(response.getStartTime());

        assertNull(response.getEndTime());

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(

                argThat(hours ->

                    !hours.isWorkingDay()

                    && hours.getStartTime() == null

                    && hours.getEndTime() == null));

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 9: CHANGE START TIME
    // ==========================================

    @Test
    void shouldNotifyWhenStartTimeChanges() {

        EmployeeWorkingHours existing =
            existingMonday();

        LocalTime newStart =
            LocalTime.of(10, 0);

        EmployeeWorkingHoursResponse response =
            save(

                createRequest(

                    MONDAY,

                    true,

                    newStart,

                    END_TIME));

        assertEquals(
            newStart,
            response.getStartTime());

        assertEquals(
            newStart,
            existing.getStartTime());

        verify(workingHoursRepository)
            .save(existing);

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(existing);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 10: CHANGE END TIME
    // ==========================================

    @Test
    void shouldNotifyWhenEndTimeChanges() {

        EmployeeWorkingHours existing =
            existingMonday();

        LocalTime newEnd =
            LocalTime.of(20, 0);

        EmployeeWorkingHoursResponse response =
            save(

                createRequest(

                    MONDAY,

                    true,

                    START_TIME,

                    newEnd));

        assertEquals(
            newEnd,
            response.getEndTime());

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(existing);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 11: WORKING DAY TO DAY OFF
    // ==========================================

    @Test
    void shouldNotifyWhenWorkingDayBecomesDayOff() {

        EmployeeWorkingHours existing =
            existingMonday();

        save(

            createRequest(

                MONDAY,

                false,

                null,

                null));

        assertFalse(existing.isWorkingDay());

        assertNull(existing.getStartTime());

        assertNull(existing.getEndTime());

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(existing);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 12: DAY OFF TO WORKING DAY
    // ==========================================

    @Test
    void shouldNotifyWhenDayOffBecomesWorkingDay() {

        EmployeeWorkingHours existing =
            createWorkingHours(

                MONDAY,

                false,

                null,

                null);

        when(workingHoursRepository
            .findByEmployeeIdAndDayOfWeek(

                EMPLOYEE_ID,

                MONDAY))

            .thenReturn(Optional.of(existing));

        save(validRequest());

        assertTrue(existing.isWorkingDay());

        assertEquals(
            START_TIME,
            existing.getStartTime());

        assertEquals(
            END_TIME,
            existing.getEndTime());

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(existing);

        verifyNoMoreInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 13: UNCHANGED WORKING HOURS
    // ==========================================

    @Test
    void shouldNotNotifyWhenWorkingHoursAreUnchanged() {

        EmployeeWorkingHours existing =
            existingMonday();

        EmployeeWorkingHoursResponse response =
            save(validRequest());

        assertNotNull(response);

        verify(workingHoursRepository)
            .save(existing);

        verify(workingHoursRepository)
            .flush();

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 14: UNCHANGED DAY OFF
    // ==========================================

    @Test
    void shouldNotNotifyWhenDayOffIsUnchanged() {

        EmployeeWorkingHours existing =
            createWorkingHours(

                MONDAY,

                false,

                null,

                null);

        when(workingHoursRepository
            .findByEmployeeIdAndDayOfWeek(

                EMPLOYEE_ID,

                MONDAY))

            .thenReturn(Optional.of(existing));

        save(

            createRequest(

                MONDAY,

                false,

                START_TIME,

                END_TIME));

        assertFalse(existing.isWorkingDay());

        assertNull(existing.getStartTime());

        assertNull(existing.getEndTime());

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 15: CREATE WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldCreateWeeklyScheduleAndNotifyOnce() {

        List<EmployeeWorkingHoursRequest> requests =
            weeklyRequests();

        Collections.reverse(requests);

        List<EmployeeWorkingHoursResponse> response =
            saveWeek(requests);

        assertEquals(7, response.size());

        assertEquals(

            Arrays.asList(DayOfWeek.values()),

            response.stream()

                .map(
                    EmployeeWorkingHoursResponse
                        ::getDayOfWeek)

                .toList());

        verifyWeeklyNotification();

        verify(appointmentRepository, times(1))
            .findActiveFutureAppointments(

                eq(EMPLOYEE_ID),

                any(LocalDateTime.class),

                anyList(),

                eq(AppointmentStatus.IN_PROGRESS));
    }

    // ==========================================
    // TEST 16: ONE WEEKLY DAY CHANGED
    // ==========================================

    @Test
    void shouldNotifyOnceWhenOneWeeklyDayChanges() {

        mockExistingWeek();

        List<EmployeeWorkingHoursRequest> requests =
            weeklyRequests();

        requests.set(

            0,

            createRequest(

                MONDAY,

                true,

                LocalTime.of(10, 0),

                END_TIME));

        List<EmployeeWorkingHoursResponse> response =
            saveWeek(requests);

        assertEquals(7, response.size());

        assertEquals(

            LocalTime.of(10, 0),

            response.get(0).getStartTime());

        verifyWeeklyNotification();
    }

    // ==========================================
    // TEST 17: ALL WEEKLY DAYS CHANGED
    // ==========================================

    @Test
    void shouldNotifyOnceWhenAllWeeklyDaysChange() {

        mockExistingWeek();

        List<EmployeeWorkingHoursRequest> requests =
            new ArrayList<>();

        for (DayOfWeek day : DayOfWeek.values()) {

            requests.add(

                createRequest(

                    day,

                    true,

                    LocalTime.of(10, 0),

                    LocalTime.of(20, 0)));
        }

        List<EmployeeWorkingHoursResponse> response =
            saveWeek(requests);

        assertEquals(7, response.size());

        for (EmployeeWorkingHoursResponse hours
                : response) {

            assertEquals(

                LocalTime.of(10, 0),

                hours.getStartTime());

            assertEquals(

                LocalTime.of(20, 0),

                hours.getEndTime());
        }

        verifyWeeklyNotification();
    }

    // ==========================================
    // TEST 18: UNCHANGED WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldNotNotifyWhenWeeklyScheduleIsUnchanged() {

        mockExistingWeek();

        List<EmployeeWorkingHoursResponse> response =
            saveWeek(weeklyRequests());

        assertEquals(7, response.size());

        verify(workingHoursRepository, times(7))
            .save(any(EmployeeWorkingHours.class));

        verify(workingHoursRepository)
            .flush();

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 19: NULL REQUEST
    // ==========================================

    @Test
    void shouldRejectNullRequest() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> save(null));

        assertEquals(

            "INVALID_REQUEST",

            exception.getCode());

        verifyNoInteractions(

            userRepository,

            employeeRepository,

            appointmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 20: NULL DAY
    // ==========================================

    @Test
    void shouldRejectNullDayOfWeek() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> save(

                    createRequest(

                        null,

                        true,

                        START_TIME,

                        END_TIME)));

        assertEquals(

            "INVALID_WORKING_HOURS",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 21: NULL WORKING DAY
    // ==========================================

    @Test
    void shouldRejectNullWorkingDay() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> save(

                    createRequest(

                        MONDAY,

                        null,

                        START_TIME,

                        END_TIME)));

        assertEquals(

            "INVALID_WORKING_HOURS",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 22: NULL START TIME
    // ==========================================

    @Test
    void shouldRejectNullStartTime() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> save(

                    createRequest(

                        MONDAY,

                        true,

                        null,

                        END_TIME)));

        assertEquals(

            "INVALID_WORKING_HOURS",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 23: NULL END TIME
    // ==========================================

    @Test
    void shouldRejectNullEndTime() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> save(

                    createRequest(

                        MONDAY,

                        true,

                        START_TIME,

                        null)));

        assertEquals(

            "INVALID_WORKING_HOURS",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 24-25: INVALID TIME RANGE
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "09:00, 09:00",

        "18:00, 09:00"
    })
    void shouldRejectInvalidTimeRange(

            String start,

            String end) {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> save(

                    createRequest(

                        MONDAY,

                        true,

                        LocalTime.parse(start),

                        LocalTime.parse(end))));

        assertEquals(

            "INVALID_WORKING_HOURS",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 26: NULL WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldRejectNullWeeklySchedule() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> saveWeek(null));

        assertEquals(

            "INVALID_WEEKLY_SCHEDULE",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 27-28: INVALID WEEKLY SIZE
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {6, 8})
    void shouldRejectInvalidWeeklyScheduleSize(
            int size) {

        List<EmployeeWorkingHoursRequest> requests =
            weeklyRequests();

        if (size == 6) {

            requests.remove(0);

        } else {

            requests.add(validRequest());
        }

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> saveWeek(requests));

        assertEquals(

            "INVALID_WEEKLY_SCHEDULE",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 29: DUPLICATE WEEKLY DAY
    // ==========================================

    @Test
    void shouldRejectDuplicateWeeklyDay() {

        List<EmployeeWorkingHoursRequest> requests =
            weeklyRequests();

        requests.set(6, validRequest());

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> saveWeek(requests));

        assertEquals(

            "DUPLICATE_WORKING_DAY",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 30: ACTIVE APPOINTMENT ON DAY OFF
    // ==========================================

    @Test
    void shouldRejectDayOffWithActiveAppointment() {

        mockAppointments(

            createAppointment(

                MONDAY,

                LocalTime.of(10, 0),

                LocalTime.of(11, 0)));

        ConflictException exception =
            assertThrows(

                ConflictException.class,

                () -> save(

                    createRequest(

                        MONDAY,

                        false,

                        null,

                        null)));

        assertEquals(

            "APPOINTMENT_SCHEDULE_CONFLICT",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 31-32: APPOINTMENT OUTSIDE HOURS
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "08:00, 10:00",

        "17:00, 19:00"
    })
    void shouldRejectAppointmentOutsideWorkingHours(

            String start,

            String end) {

        mockAppointments(

            createAppointment(

                MONDAY,

                LocalTime.parse(start),

                LocalTime.parse(end)));

        ConflictException exception =
            assertThrows(

                ConflictException.class,

                () -> save(validRequest()));

        assertEquals(

            "APPOINTMENT_SCHEDULE_CONFLICT",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 33: APPOINTMENT INSIDE HOURS
    // ==========================================

    @Test
    void shouldAllowAppointmentInsideWorkingHours() {

        mockAppointments(

            createAppointment(

                MONDAY,

                START_TIME,

                END_TIME));

        EmployeeWorkingHoursResponse response =
            save(validRequest());

        assertNotNull(response);

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(any());
    }

    // ==========================================
    // TEST 34: APPOINTMENT ON DIFFERENT DAY
    // ==========================================

    @Test
    void shouldIgnoreAppointmentOnDifferentDay() {

        mockAppointments(

            createAppointment(

                DayOfWeek.TUESDAY,

                LocalTime.of(10, 0),

                LocalTime.of(11, 0)));

        EmployeeWorkingHoursResponse response =
            save(

                createRequest(

                    MONDAY,

                    false,

                    null,

                    null));

        assertNotNull(response);

        verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(any());
    }

    // ==========================================
    // TEST 35: WEEKLY CONFLICT BEFORE ANY WRITE
    // ==========================================

    @Test
    void shouldRejectEntireWeekBeforeSavingWhenConflictExists() {

        mockAppointments(

            createAppointment(

                DayOfWeek.SUNDAY,

                LocalTime.of(10, 0),

                LocalTime.of(11, 0)));

        List<EmployeeWorkingHoursRequest> requests =
            weeklyRequests();

        requests.set(

            6,

            createRequest(

                DayOfWeek.SUNDAY,

                false,

                null,

                null));

        ConflictException exception =
            assertThrows(

                ConflictException.class,

                () -> saveWeek(requests));

        assertEquals(

            "APPOINTMENT_SCHEDULE_CONFLICT",

            exception.getCode());

        verifyNoInteractions(
            workingHoursRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 36: OWNER NOT FOUND
    // ==========================================

    @Test
    void shouldRejectUnknownOwner() {

        when(userRepository.findByEmail(OWNER_EMAIL))
            .thenReturn(Optional.empty());

        UnauthorizedException exception =
            assertThrows(

                UnauthorizedException.class,

                () -> save(validRequest()));

        assertEquals(

            "USER_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(employeeRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 37: INVALID OWNER ROLE
    // ==========================================

    @Test
    void shouldRejectUserWithoutOwnerRole() {

        when(owner.getRole())
            .thenReturn("CUSTOMER");

        ForbiddenException exception =
            assertThrows(

                ForbiddenException.class,

                () -> save(validRequest()));

        assertEquals(

            "OWNER_ROLE_REQUIRED",

            exception.getCode());

        verifyNoInteractions(employeeRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 38: EMPLOYEE NOT OWNED
    // ==========================================

    @Test
    void shouldRejectEmployeeNotOwnedByCurrentOwner() {

        when(employeeRepository
            .findOwnedEmployeeForUpdate(

                EMPLOYEE_ID,

                OWNER_ID))

            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> save(validRequest()));

        assertEquals(

            "EMPLOYEE_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(appointmentRepository);

        verifyNoWrite();
    }

    // ==========================================
    // TEST 39: READ WITH UNKNOWN OWNER
    // ==========================================

    @Test
    void shouldRejectReadWhenOwnerDoesNotExist() {

        when(userRepository.findByEmail(OWNER_EMAIL))
            .thenReturn(Optional.empty());

        UnauthorizedException exception =
            assertThrows(

                UnauthorizedException.class,

                () -> employeeWorkingHoursService

                    .getWorkingHours(

                        EMPLOYEE_ID,

                        OWNER_EMAIL));

        assertEquals(

            "USER_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(

            employeeRepository,

            workingHoursRepository,

            employeeNotificationService);
    }

    // ==========================================
    // TEST 40: READ WITH INVALID ROLE
    // ==========================================

    @Test
    void shouldRejectReadWithoutOwnerRole() {

        when(owner.getRole())
            .thenReturn("EMPLOYEE");

        ForbiddenException exception =
            assertThrows(

                ForbiddenException.class,

                () -> employeeWorkingHoursService

                    .getWorkingHours(

                        EMPLOYEE_ID,

                        OWNER_EMAIL));

        assertEquals(

            "OWNER_ROLE_REQUIRED",

            exception.getCode());

        verifyNoInteractions(

            employeeRepository,

            workingHoursRepository,

            employeeNotificationService);
    }

    // ==========================================
    // TEST 41: READ EMPLOYEE NOT OWNED
    // ==========================================

    @Test
    void shouldRejectReadForAnotherOwnersEmployee() {

        when(employeeRepository
            .findByIdAndBarberShopOwnerId(

                EMPLOYEE_ID,

                OWNER_ID))

            .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> employeeWorkingHoursService

                    .getWorkingHours(

                        EMPLOYEE_ID,

                        OWNER_EMAIL));

        assertEquals(

            "EMPLOYEE_NOT_FOUND",

            exception.getCode());

        verifyNoInteractions(

            workingHoursRepository,

            employeeNotificationService);
    }

    // ==========================================
    // TEST 42: SORTED WORKING HOURS
    // ==========================================

    @Test
    void shouldReturnWorkingHoursSortedByDay() {

        EmployeeWorkingHours monday =
            createWorkingHours(

                MONDAY,

                true,

                START_TIME,

                END_TIME);

        EmployeeWorkingHours wednesday =
            createWorkingHours(

                DayOfWeek.WEDNESDAY,

                true,

                START_TIME,

                END_TIME);

        EmployeeWorkingHours sunday =
            createWorkingHours(

                DayOfWeek.SUNDAY,

                false,

                null,

                null);

        when(workingHoursRepository
            .findByEmployeeId(EMPLOYEE_ID))

            .thenReturn(

                List.of(

                    sunday,

                    wednesday,

                    monday));

        List<EmployeeWorkingHoursResponse> response =
            employeeWorkingHoursService

                .getWorkingHours(

                    EMPLOYEE_ID,

                    OWNER_EMAIL);

        assertEquals(3, response.size());

        assertEquals(

            MONDAY,

            response.get(0).getDayOfWeek());

        assertEquals(

            DayOfWeek.WEDNESDAY,

            response.get(1).getDayOfWeek());

        assertEquals(

            DayOfWeek.SUNDAY,

            response.get(2).getDayOfWeek());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 43: EMPTY WORKING HOURS
    // ==========================================

    @Test
    void shouldReturnEmptyWorkingHoursList() {

        when(workingHoursRepository
            .findByEmployeeId(EMPLOYEE_ID))

            .thenReturn(List.of());

        List<EmployeeWorkingHoursResponse> response =
            employeeWorkingHoursService

                .getWorkingHours(

                    EMPLOYEE_ID,

                    OWNER_EMAIL);

        assertNotNull(response);

        assertTrue(response.isEmpty());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 44: GET WORKING HOURS BY DAY
    // ==========================================

    @Test
    void shouldReturnWorkingHoursByDay() {

        existingMonday();

        EmployeeWorkingHoursResponse response =
            employeeWorkingHoursService

                .getWorkingHoursByDay(

                    EMPLOYEE_ID,

                    MONDAY,

                    OWNER_EMAIL);

        assertNotNull(response);

        assertEquals(

            MONDAY,

            response.getDayOfWeek());

        assertEquals(

            START_TIME,

            response.getStartTime());

        assertEquals(

            END_TIME,

            response.getEndTime());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 45: NULL DAY FOR READ
    // ==========================================

    @Test
    void shouldRejectNullDayWhenReadingWorkingHours() {

        BadRequestException exception =
            assertThrows(

                BadRequestException.class,

                () -> employeeWorkingHoursService

                    .getWorkingHoursByDay(

                        EMPLOYEE_ID,

                        null,

                        OWNER_EMAIL));

        assertEquals(

            "INVALID_WORKING_HOURS",

            exception.getCode());

        verifyNoInteractions(

            userRepository,

            employeeRepository,

            workingHoursRepository,

            employeeNotificationService);
    }

    // ==========================================
    // TEST 46: WORKING HOURS NOT FOUND
    // ==========================================

    @Test
    void shouldRejectMissingWorkingHoursForDay() {

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> employeeWorkingHoursService

                    .getWorkingHoursByDay(

                        EMPLOYEE_ID,

                        MONDAY,

                        OWNER_EMAIL));

        assertEquals(

            "WORKING_HOURS_NOT_FOUND",

            exception.getCode());

        verifyNoWrite();
    }

    // ==========================================
    // TEST 47: SINGLE SAVE FLUSH FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenSingleSaveFlushFails() {

        RuntimeException expected =
            new RuntimeException("Database error");

        doThrow(expected)

            .when(workingHoursRepository)

            .flush();

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                () -> save(validRequest()));

        assertSame(expected, actual);

        verify(workingHoursRepository)
            .save(any(EmployeeWorkingHours.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 48: WEEKLY SAVE FLUSH FAILURE
    // ==========================================

    @Test
    void shouldNotNotifyWhenWeeklySaveFlushFails() {

        RuntimeException expected =
            new RuntimeException("Database error");

        doThrow(expected)

            .when(workingHoursRepository)

            .flush();

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                () -> saveWeek(weeklyRequests()));

        assertSame(expected, actual);

        verify(workingHoursRepository, times(7))
            .save(any(EmployeeWorkingHours.class));

        verifyNoInteractions(
            employeeNotificationService);
    }

    // ==========================================
    // TEST 49: SINGLE NOTIFICATION FAILURE
    // ==========================================

    @Test
    void shouldPropagateSingleNotificationFailure() {

        RuntimeException expected =
            new RuntimeException("Notification error");

        when(employeeNotificationService

            .notifyWorkingHoursUpdated(

                any(EmployeeWorkingHours.class)))

            .thenThrow(expected);

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                () -> save(validRequest()));

        assertSame(expected, actual);

        InOrder order = inOrder(

            workingHoursRepository,

            employeeNotificationService);

        order.verify(workingHoursRepository)
            .save(any(EmployeeWorkingHours.class));

        order.verify(workingHoursRepository)
            .flush();

        order.verify(employeeNotificationService)
            .notifyWorkingHoursUpdated(any());
    }

    // ==========================================
    // TEST 50: WEEKLY NOTIFICATION FAILURE
    // ==========================================

    @Test
    void shouldPropagateWeeklyNotificationFailure() {

        RuntimeException expected =
            new RuntimeException("Notification error");

        when(employeeNotificationService

            .notifyWeeklyScheduleUpdated(employee))

            .thenThrow(expected);

        RuntimeException actual =
            assertThrows(

                RuntimeException.class,

                () -> saveWeek(weeklyRequests()));

        assertSame(expected, actual);

        InOrder order = inOrder(

            workingHoursRepository,

            employeeNotificationService);

        order.verify(workingHoursRepository, times(7))
            .save(any(EmployeeWorkingHours.class));

        order.verify(workingHoursRepository)
            .flush();

        order.verify(employeeNotificationService)
            .notifyWeeklyScheduleUpdated(employee);

        verify(employeeNotificationService, never())
            .notifyWorkingHoursUpdated(any());
    }
}