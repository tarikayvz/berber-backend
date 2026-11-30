package com.berberapp.service;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.berberapp.dto.EmployeeLeaveRequest;
import com.berberapp.dto.EmployeeLeaveResponse;
import com.berberapp.entity.Appointment;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.User;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeLeaveRequestRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeLeaveServiceTest {
    // ==========================================
    // CONSTANTS
    // ==========================================
    private static final Long OWNER_ID = 1L;
    private static final Long EMPLOYEE_ID = 10L;
    private static final Long LEAVE_ID = 100L;
    private static final String OWNER_EMAIL =
        "owner@test.com";
    private static final String REASON =
        "Kisisel izin";
    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    // ==========================================
    // MOCKS
    // ==========================================
    @Mock
    private EmployeeLeaveRepository leaveRepository;

    @Mock
    private EmployeeLeaveRequestRepository leaveRequestRepository;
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
    private EmployeeLeaveService employeeLeaveService;
    // ==========================================
    // SETUP
    // ==========================================
    @BeforeEach
    void setUp() {
        EmployeeLeaveValidationService validationService =
            new EmployeeLeaveValidationService(
                leaveRepository, appointmentRepository);

        employeeLeaveService = new EmployeeLeaveService(
            leaveRepository,
            employeeRepository,
            userRepository,
            validationService,
            employeeNotificationService,
            leaveRequestRepository);

        when(leaveRequestRepository.findByApprovedLeaveIdForUpdate(LEAVE_ID))
            .thenReturn(Optional.empty());

        startDateTime = LocalDateTime.now(ZONE_ID)
            .plusDays(7)
            .withHour(9)
            .withMinute(0)
            .withSecond(0)
            .withNano(0);
        endDateTime = startDateTime.plusHours(8);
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
        when(leaveRepository.findOverlappingLeaves(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class)))
            .thenReturn(List.of());
        when(appointmentRepository
            .findOverlappingAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                anyList()))
            .thenReturn(List.of());
        when(leaveRepository.saveAndFlush(
                any(EmployeeLeave.class)))
            .thenAnswer(invocation ->
                invocation.getArgument(0));
    }
    // ==========================================
    // HELPER: CREATE REQUEST
    // ==========================================
    private EmployeeLeaveRequest createRequest(
            LeaveType leaveType,
            LocalDateTime start,
            LocalDateTime end,
            String reason) {
        EmployeeLeaveRequest request =
            mock(EmployeeLeaveRequest.class);
        when(request.getLeaveType())
            .thenReturn(leaveType);
        when(request.getStartDateTime())
            .thenReturn(start);
        when(request.getEndDateTime())
            .thenReturn(end);
        when(request.getReason())
            .thenReturn(reason);
        return request;
    }
    private EmployeeLeaveRequest validRequest() {
        return createRequest(
            LeaveType.PERSONAL_LEAVE,
            startDateTime,
            endDateTime,
            REASON);
    }
    // ==========================================
    // HELPER: EXISTING LEAVE
    // ==========================================
    private EmployeeLeave existingLeave() {
        EmployeeLeave leave =
            spy(new EmployeeLeave());
        doReturn(LEAVE_ID)
            .when(leave)
            .getId();
        leave.setEmployee(employee);
        leave.setLeaveType(
            LeaveType.PERSONAL_LEAVE);
        leave.setStartDateTime(startDateTime);
        leave.setEndDateTime(endDateTime);
        leave.setReason(REASON);
        when(leaveRepository
            .findByIdAndEmployeeBarberShopOwnerId(
                LEAVE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(leave));
        return leave;
    }
    private EmployeeLeave anotherLeave() {
        EmployeeLeave leave =
            mock(EmployeeLeave.class);
        when(leave.getId())
            .thenReturn(200L);
        return leave;
    }
    // ==========================================
    // HELPER: SERVICE CALLS
    // ==========================================
    private EmployeeLeaveResponse create(
            EmployeeLeaveRequest request) {
        return employeeLeaveService.createLeave(
            EMPLOYEE_ID,
            request,
            OWNER_EMAIL);
    }
    private EmployeeLeaveResponse update(
            EmployeeLeaveRequest request) {
        return employeeLeaveService.updateLeave(
            EMPLOYEE_ID,
            LEAVE_ID,
            request,
            OWNER_EMAIL);
    }
    private void delete() {
        employeeLeaveService.deleteLeave(
            EMPLOYEE_ID,
            LEAVE_ID,
            OWNER_EMAIL);
    }
    // ==========================================
    // HELPER: VERIFY NO WRITE
    // ==========================================
    private void verifyNoWrite() {
        verify(leaveRequestRepository, never()).saveAndFlush(any());
        verify(leaveRepository, never())
            .saveAndFlush(any(EmployeeLeave.class));
        verify(leaveRepository, never())
            .delete(any(EmployeeLeave.class));
        verify(leaveRepository, never())
            .flush();
        verifyNoInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // HELPER: MOCK OVERLAPPING LEAVES
    // ==========================================
    private void mockOverlappingLeaves(
            EmployeeLeave... leaves) {
        when(leaveRepository.findOverlappingLeaves(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class)))
            .thenReturn(List.of(leaves));
    }
    // ==========================================
    // HELPER: MOCK APPOINTMENT CONFLICT
    // ==========================================
    private void mockAppointmentConflict() {
        Appointment appointment =
            mock(Appointment.class);
        when(appointmentRepository
            .findOverlappingAppointments(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                anyList()))
            .thenReturn(List.of(appointment));
    }
    // ==========================================
    // TEST 1-4: CREATE ALL LEAVE TYPES
    // ==========================================
    @ParameterizedTest
    @EnumSource(LeaveType.class)
    void shouldCreateAllLeaveTypes(
            LeaveType leaveType) {
        EmployeeLeaveResponse response =
            create(createRequest(
                leaveType,
                startDateTime,
                endDateTime,
                REASON));
        assertNotNull(response);
        assertEquals(
            leaveType,
            response.getLeaveType());
        assertEquals(
            startDateTime,
            response.getStartDateTime());
        assertEquals(
            endDateTime,
            response.getEndDateTime());
        verify(employeeRepository)
            .findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID);
        InOrder order = inOrder(
            leaveRepository,
            employeeNotificationService);
        order.verify(leaveRepository)
            .saveAndFlush(any(EmployeeLeave.class));
        order.verify(employeeNotificationService)
            .notifyLeaveCreated(
                argThat(leave ->
                    leave.getEmployee() == employee
                    && leave.getLeaveType() == leaveType
                    && startDateTime.equals(
                        leave.getStartDateTime())
                    && endDateTime.equals(
                        leave.getEndDateTime())));
        verifyNoMoreInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 5: NORMALIZE REASON
    // ==========================================
    @Test
    void shouldTrimLeaveReason() {
        EmployeeLeaveResponse response =
            create(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                endDateTime,
                "   Kisisel izin   "));
        assertEquals(
            REASON,
            response.getReason());
        verify(employeeNotificationService)
            .notifyLeaveCreated(
                argThat(leave ->
                    REASON.equals(leave.getReason())));
    }
    // ==========================================
    // TEST 6: NULL REASON
    // ==========================================
    @Test
    void shouldAllowNullReason() {
        EmployeeLeaveResponse response =
            create(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                endDateTime,
                null));
        assertNull(response.getReason());
        verify(employeeNotificationService)
            .notifyLeaveCreated(
                argThat(leave ->
                    leave.getReason() == null));
    }
    // ==========================================
    // TEST 7: UPDATE LEAVE TYPE
    // ==========================================
    @Test
    void shouldNotifyWhenLeaveTypeChanges() {
        EmployeeLeave leave = existingLeave();
        EmployeeLeaveResponse response =
            update(createRequest(
                LeaveType.ANNUAL_LEAVE,
                startDateTime,
                endDateTime,
                REASON));
        assertEquals(
            LeaveType.ANNUAL_LEAVE,
            response.getLeaveType());
        verify(leaveRepository)
            .saveAndFlush(leave);
        verify(employeeNotificationService)
            .notifyLeaveUpdated(leave);
        verifyNoMoreInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 8: UPDATE START DATE
    // ==========================================
    @Test
    void shouldNotifyWhenStartDateChanges() {
        EmployeeLeave leave = existingLeave();
        LocalDateTime newStart =
            startDateTime.plusHours(1);
        EmployeeLeaveResponse response =
            update(createRequest(
                LeaveType.PERSONAL_LEAVE,
                newStart,
                endDateTime,
                REASON));
        assertEquals(
            newStart,
            response.getStartDateTime());
        verify(employeeNotificationService)
            .notifyLeaveUpdated(leave);
    }
    // ==========================================
    // TEST 9: UPDATE END DATE
    // ==========================================
    @Test
    void shouldNotifyWhenEndDateChanges() {
        EmployeeLeave leave = existingLeave();
        LocalDateTime newEnd =
            endDateTime.plusHours(2);
        EmployeeLeaveResponse response =
            update(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                newEnd,
                REASON));
        assertEquals(
            newEnd,
            response.getEndDateTime());
        verify(employeeNotificationService)
            .notifyLeaveUpdated(leave);
    }
    // ==========================================
    // TEST 10: UPDATE REASON
    // ==========================================
    @Test
    void shouldNotifyWhenReasonChanges() {
        EmployeeLeave leave = existingLeave();
        EmployeeLeaveResponse response =
            update(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                endDateTime,
                "Yeni izin aciklamasi"));
        assertEquals(
            "Yeni izin aciklamasi",
            response.getReason());
        verify(employeeNotificationService)
            .notifyLeaveUpdated(leave);
    }
    // ==========================================
    // TEST 11: UNCHANGED LEAVE
    // ==========================================
    @Test
    void shouldNotNotifyWhenLeaveIsUnchanged() {
        EmployeeLeave leave = existingLeave();
        EmployeeLeaveResponse response =
            update(validRequest());
        assertNotNull(response);
        verify(leaveRepository)
            .saveAndFlush(leave);
        verifyNoInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 12: NORMALIZED REASON UNCHANGED
    // ==========================================
    @Test
    void shouldNotNotifyWhenOnlyWhitespaceChanges() {
        EmployeeLeave leave = existingLeave();
        EmployeeLeaveResponse response =
            update(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                endDateTime,
                "   Kisisel izin   "));
        assertEquals(
            REASON,
            response.getReason());
        verify(leaveRepository)
            .saveAndFlush(leave);
        verifyNoInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 13: REMOVE REASON
    // ==========================================
    @Test
    void shouldNotifyWhenReasonBecomesNull() {
        EmployeeLeave leave = existingLeave();
        EmployeeLeaveResponse response =
            update(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                endDateTime,
                null));
        assertNull(response.getReason());
        verify(employeeNotificationService)
            .notifyLeaveUpdated(leave);
    }
    // ==========================================
    // TEST 14: MULTIPLE CHANGES
    // ==========================================
    @Test
    void shouldNotifyOnlyOnceWhenMultipleFieldsChange() {
        EmployeeLeave leave = existingLeave();
        update(createRequest(
            LeaveType.ANNUAL_LEAVE,
            startDateTime.plusDays(1),
            endDateTime.plusDays(1),
            "Yillik izin"));
        InOrder order = inOrder(
            leaveRepository,
            employeeNotificationService);
        order.verify(leaveRepository)
            .saveAndFlush(leave);
        order.verify(employeeNotificationService)
            .notifyLeaveUpdated(leave);
        verifyNoMoreInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 15: DELETE LEAVE
    // ==========================================
    @Test
    void shouldDeleteLeaveAndNotifyEmployee() {
        EmployeeLeave leave = existingLeave();
        assertDoesNotThrow(this::delete);
        InOrder order = inOrder(
            leaveRequestRepository,
            leaveRepository,
            employeeNotificationService);
        order.verify(leaveRequestRepository)
            .findByApprovedLeaveIdForUpdate(LEAVE_ID);
        verify(leaveRequestRepository, never()).saveAndFlush(any());
        order.verify(leaveRepository)
            .delete(leave);
        order.verify(leaveRepository)
            .flush();
        order.verify(employeeNotificationService)
            .notifyLeaveDeleted(leave);
        verifyNoMoreInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 16: DELETE MISSING LEAVE
    // ==========================================
    @Test
    void shouldRejectDeletingMissingLeave() {
        when(leaveRepository
            .findByIdAndEmployeeBarberShopOwnerId(
                LEAVE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                this::delete);
        assertEquals(
            "LEAVE_NOT_FOUND",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 17: DELETE ANOTHER EMPLOYEE LEAVE
    // ==========================================
    @Test
    void shouldRejectDeletingAnotherEmployeeLeave() {
        EmployeeLeave leave = existingLeave();
        Employee anotherEmployee =
            mock(Employee.class);
        when(anotherEmployee.getId())
            .thenReturn(999L);
        leave.setEmployee(anotherEmployee);
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                this::delete);
        assertEquals(
            "LEAVE_NOT_FOUND",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 18-19: STARTED OR COMPLETED LEAVE
    // ==========================================
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectDeletingStartedOrCompletedLeave(
            boolean completed) {
        EmployeeLeave leave = existingLeave();
        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);
        leave.setStartDateTime(
            now.minusHours(2));
        leave.setEndDateTime(
            completed
                ? now.minusHours(1)
                : now.plusHours(1));
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                this::delete);
        assertEquals(
            "LEAVE_ALREADY_STARTED",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 20: NULL REQUEST
    // ==========================================
    @Test
    void shouldRejectNullRequest() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(null));
        assertEquals(
            "INVALID_REQUEST",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 21: NULL LEAVE TYPE
    // ==========================================
    @Test
    void shouldRejectNullLeaveType() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(createRequest(
                    null,
                    startDateTime,
                    endDateTime,
                    REASON)));
        assertEquals(
            "INVALID_LEAVE_TYPE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 22-23: NULL DATES
    // ==========================================
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectMissingLeaveDates(
            boolean missingStart) {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(createRequest(
                    LeaveType.PERSONAL_LEAVE,
                    missingStart
                        ? null : startDateTime,
                    missingStart
                        ? endDateTime : null,
                    REASON)));
        assertEquals(
            "INVALID_LEAVE_DATE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 24-25: INVALID DATE RANGE
    // ==========================================
    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectInvalidDateRange(
            int endHourOffset) {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(createRequest(
                    LeaveType.PERSONAL_LEAVE,
                    startDateTime,
                    startDateTime.plusHours(
                        endHourOffset),
                    REASON)));
        assertEquals(
            "INVALID_LEAVE_DATE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 26: PAST START DATE
    // ==========================================
    @Test
    void shouldRejectLeaveInPast() {
        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(createRequest(
                    LeaveType.PERSONAL_LEAVE,
                    now.minusDays(1),
                    now.plusDays(1),
                    REASON)));
        assertEquals(
            "LEAVE_IN_PAST",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 27: REASON TOO LONG
    // ==========================================
    @Test
    void shouldRejectReasonLongerThan1000Characters() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(createRequest(
                    LeaveType.PERSONAL_LEAVE,
                    startDateTime,
                    endDateTime,
                    "A".repeat(1001))));
        assertEquals(
            "INVALID_LEAVE_REASON",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 28: MAXIMUM REASON LENGTH
    // ==========================================
    @Test
    void shouldAllowReasonWith1000Characters() {
        String reason = "A".repeat(1000);
        EmployeeLeaveResponse response =
            create(createRequest(
                LeaveType.PERSONAL_LEAVE,
                startDateTime,
                endDateTime,
                reason));
        assertEquals(
            reason,
            response.getReason());
        verify(employeeNotificationService)
            .notifyLeaveCreated(any());
    }
    // ==========================================
    // TEST 29: CREATE OVERLAPPING LEAVE
    // ==========================================
    @Test
    void shouldRejectOverlappingLeaveOnCreate() {
        mockOverlappingLeaves(anotherLeave());
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> create(validRequest()));
        assertEquals(
            "OVERLAPPING_LEAVE",
            exception.getCode());
        verifyNoInteractions(appointmentRepository);
        verifyNoWrite();
    }
    // ==========================================
    // TEST 30: EXCLUDE CURRENT LEAVE
    // ==========================================
    @Test
    void shouldExcludeCurrentLeaveFromOverlapCheck() {
        EmployeeLeave leave = existingLeave();
        mockOverlappingLeaves(leave);
        EmployeeLeaveResponse response =
            update(validRequest());
        assertNotNull(response);
        verify(leaveRepository)
            .saveAndFlush(leave);
        verifyNoInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 31: UPDATE OVERLAPPING LEAVE
    // ==========================================
    @Test
    void shouldRejectOverlappingLeaveOnUpdate() {
        existingLeave();
        mockOverlappingLeaves(anotherLeave());
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> update(validRequest()));
        assertEquals(
            "OVERLAPPING_LEAVE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 32: SELF AND ANOTHER LEAVE
    // ==========================================
    @Test
    void shouldRejectOverlapWhenCurrentAndOtherLeaveExist() {
        EmployeeLeave leave = existingLeave();
        mockOverlappingLeaves(
            leave,
            anotherLeave());
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> update(validRequest()));
        assertEquals(
            "OVERLAPPING_LEAVE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 33: CREATE APPOINTMENT CONFLICT
    // ==========================================
    @Test
    void shouldRejectAppointmentConflictOnCreate() {
        mockAppointmentConflict();
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> create(validRequest()));
        assertEquals(
            "LEAVE_APPOINTMENT_CONFLICT",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 34: UPDATE APPOINTMENT CONFLICT
    // ==========================================
    @Test
    void shouldRejectAppointmentConflictOnUpdate() {
        EmployeeLeave leave = existingLeave();
        mockAppointmentConflict();
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> update(createRequest(
                    LeaveType.PERSONAL_LEAVE,
                    startDateTime.plusHours(1),
                    endDateTime,
                    REASON)));
        assertEquals(
            "LEAVE_APPOINTMENT_CONFLICT",
            exception.getCode());
        // Basarisiz islem entityyi degistirmemeli.
        assertEquals(
            startDateTime,
            leave.getStartDateTime());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 35: BLOCKING APPOINTMENT STATUSES
    // ==========================================
    @Test
    void shouldCheckOnlyBlockingAppointmentStatuses() {
        create(validRequest());
        verify(appointmentRepository)
            .findOverlappingAppointments(
                eq(EMPLOYEE_ID),
                eq(startDateTime),
                eq(endDateTime),
                argThat(statuses ->
                    statuses.size() == 3
                    && statuses.contains(
                        AppointmentStatus.PENDING)
                    && statuses.contains(
                        AppointmentStatus.CONFIRMED)
                    && statuses.contains(
                        AppointmentStatus.IN_PROGRESS)));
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
                () -> create(validRequest()));
        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());
        verifyNoInteractions(employeeRepository);
        verifyNoWrite();
    }
    // ==========================================
    // TEST 37-39: INVALID OWNER ROLES
    // ==========================================
    @ParameterizedTest
    @ValueSource(strings = {
        "CUSTOMER",
        "EMPLOYEE",
        "ADMIN"
    })
    void shouldRejectUserWithoutOwnerRole(
            String role) {
        when(owner.getRole())
            .thenReturn(role);
        ForbiddenException exception =
            assertThrows(
                ForbiddenException.class,
                () -> create(validRequest()));
        assertEquals(
            "OWNER_ROLE_REQUIRED",
            exception.getCode());
        verifyNoInteractions(employeeRepository);
        verifyNoWrite();
    }
    // ==========================================
    // TEST 40: EMPLOYEE NOT OWNED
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
                () -> create(validRequest()));
        assertEquals(
            "EMPLOYEE_NOT_FOUND",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 41: INACTIVE EMPLOYEE CREATE
    // ==========================================
    @Test
    void shouldRejectCreatingLeaveForInactiveEmployee() {
        when(employee.isActive())
            .thenReturn(false);
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> create(validRequest()));
        assertEquals(
            "EMPLOYEE_INACTIVE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 42: INACTIVE EMPLOYEE UPDATE
    // ==========================================
    @Test
    void shouldRejectUpdatingLeaveForInactiveEmployee() {
        existingLeave();
        when(employee.isActive())
            .thenReturn(false);
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> update(validRequest()));
        assertEquals(
            "EMPLOYEE_INACTIVE",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 43: UPDATE STARTED LEAVE
    // ==========================================
    @Test
    void shouldRejectUpdatingStartedLeave() {
        EmployeeLeave leave = existingLeave();
        leave.setStartDateTime(
            LocalDateTime.now(ZONE_ID)
                .minusHours(1));
        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> update(validRequest()));
        assertEquals(
            "LEAVE_ALREADY_STARTED",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 44: GET EMPLOYEE LEAVES
    // ==========================================
    @Test
    void shouldReturnEmployeeLeaves() {
        EmployeeLeave leave = existingLeave();
        when(leaveRepository
            .findByEmployeeIdOrderByStartDateTimeAsc(
                EMPLOYEE_ID))
            .thenReturn(List.of(leave));
        List<EmployeeLeaveResponse> response =
            employeeLeaveService.getEmployeeLeaves(
                EMPLOYEE_ID,
                OWNER_EMAIL);
        assertEquals(1, response.size());
        assertEquals(
            LEAVE_ID,
            response.get(0).getId());
        assertEquals(
            REASON,
            response.get(0).getReason());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 45: EMPTY LEAVE LIST
    // ==========================================
    @Test
    void shouldReturnEmptyLeaveList() {
        when(leaveRepository
            .findByEmployeeIdOrderByStartDateTimeAsc(
                EMPLOYEE_ID))
            .thenReturn(List.of());
        List<EmployeeLeaveResponse> response =
            employeeLeaveService.getEmployeeLeaves(
                EMPLOYEE_ID,
                OWNER_EMAIL);
        assertNotNull(response);
        assertTrue(response.isEmpty());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 46: GET LEAVE DETAILS
    // ==========================================
    @Test
    void shouldReturnOwnedLeaveDetails() {
        existingLeave();
        EmployeeLeaveResponse response =
            employeeLeaveService.getLeaveById(
                LEAVE_ID,
                OWNER_EMAIL);
        assertNotNull(response);
        assertEquals(
            LEAVE_ID,
            response.getId());
        assertEquals(
            LeaveType.PERSONAL_LEAVE,
            response.getLeaveType());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 47: MISSING LEAVE DETAILS
    // ==========================================
    @Test
    void shouldRejectMissingLeaveDetails() {
        when(leaveRepository
            .findByIdAndEmployeeBarberShopOwnerId(
                LEAVE_ID,
                OWNER_ID))
            .thenReturn(Optional.empty());
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> employeeLeaveService
                    .getLeaveById(
                        LEAVE_ID,
                        OWNER_EMAIL));
        assertEquals(
            "LEAVE_NOT_FOUND",
            exception.getCode());
        verifyNoWrite();
    }
    // ==========================================
    // TEST 48: SAVE FAILURE
    // ==========================================
    @Test
    void shouldNotNotifyWhenSaveAndFlushFails() {
        RuntimeException expected =
            new RuntimeException("Database error");
        when(leaveRepository.saveAndFlush(
                any(EmployeeLeave.class)))
            .thenThrow(expected);
        RuntimeException actual =
            assertThrows(
                RuntimeException.class,
                () -> create(validRequest()));
        assertSame(expected, actual);
        verifyNoInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 49: DELETE FLUSH FAILURE
    // ==========================================
    @Test
    void shouldNotNotifyWhenDeleteFlushFails() {
        EmployeeLeave leave = existingLeave();
        RuntimeException expected =
            new RuntimeException("Database error");
        doThrow(expected)
            .when(leaveRepository)
            .flush();
        RuntimeException actual =
            assertThrows(
                RuntimeException.class,
                this::delete);
        assertSame(expected, actual);
        verify(leaveRepository)
            .delete(leave);
        verifyNoInteractions(
            employeeNotificationService);
    }
    // ==========================================
    // TEST 50: NOTIFICATION FAILURE
    // ==========================================
    @Test
    void shouldPropagateNotificationFailure() {
        RuntimeException expected =
            new RuntimeException("Notification error");
        when(employeeNotificationService
            .notifyLeaveCreated(
                any(EmployeeLeave.class)))
            .thenThrow(expected);
        RuntimeException actual =
            assertThrows(
                RuntimeException.class,
                () -> create(validRequest()));
        assertSame(expected, actual);
        InOrder order = inOrder(
            leaveRepository,
            employeeNotificationService);
        order.verify(leaveRepository)
            .saveAndFlush(any(EmployeeLeave.class));
        order.verify(employeeNotificationService)
            .notifyLeaveCreated(any());
    }

    // TEST 51-54: APPROVED LEAVE REQUEST INTEGRATION
    private com.berberapp.entity.EmployeeLeaveRequest linkedRequest(EmployeeLeave leave) {
        var request = new com.berberapp.entity.EmployeeLeaveRequest();
        request.setEmployee(employee);
        request.setStatus(LeaveRequestStatus.APPROVED);
        request.setApprovedLeave(leave);
        when(leaveRequestRepository.findByApprovedLeaveIdForUpdate(LEAVE_ID))
            .thenReturn(Optional.of(request));
        return request;
    }

    @Test
    void shouldDetachApprovedRequestBeforeDeletingLeave() {
        EmployeeLeave leave = existingLeave();
        var request = linkedRequest(leave);
        delete();
        assertNull(request.getApprovedLeave());
        InOrder order = inOrder(employeeRepository, leaveRequestRepository,
                leaveRepository, employeeNotificationService);
        order.verify(employeeRepository).findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID);
        order.verify(leaveRequestRepository).findByApprovedLeaveIdForUpdate(LEAVE_ID);
        order.verify(leaveRequestRepository).saveAndFlush(request);
        order.verify(leaveRepository).delete(leave);
        order.verify(leaveRepository).flush();
        order.verify(employeeNotificationService).notifyLeaveDeleted(leave);
    }

    @Test
    void shouldPreserveApprovedRequestHistory() {
        EmployeeLeave leave = existingLeave();
        var request = linkedRequest(leave);
        LocalDateTime reviewedAt = startDateTime.minusDays(1);
        request.setReviewedAt(reviewedAt);
        request.setReviewedBy(owner);
        request.setStartDateTime(startDateTime);
        request.setEndDateTime(endDateTime);
        delete();
        assertEquals(LeaveRequestStatus.APPROVED, request.getStatus());
        assertEquals(reviewedAt, request.getReviewedAt());
        assertSame(owner, request.getReviewedBy());
        assertEquals(startDateTime, request.getStartDateTime());
        assertEquals(endDateTime, request.getEndDateTime());
        assertNull(request.getApprovedLeave());
        verify(leaveRequestRepository).saveAndFlush(request);
        verify(leaveRequestRepository, never()).delete(request);
    }

    @Test
    void shouldRejectInvalidLeaveRequestRelation() {
        EmployeeLeave leave = existingLeave();
        var request = linkedRequest(leave);
        Employee other = mock(Employee.class);
        when(other.getId()).thenReturn(999L);
        request.setEmployee(other);
        ConflictException exception = assertThrows(ConflictException.class, this::delete);
        assertEquals("INVALID_LEAVE_REQUEST_RELATION", exception.getCode());
        assertSame(leave, request.getApprovedLeave());
        verifyNoWrite();
    }

    @Test
    void shouldNotDeleteLeaveWhenRequestDetachFails() {
        EmployeeLeave leave = existingLeave();
        var request = linkedRequest(leave);
        RuntimeException expected = new RuntimeException("Database error");
        when(leaveRequestRepository.saveAndFlush(request)).thenThrow(expected);
        assertSame(expected, assertThrows(RuntimeException.class, this::delete));
        verify(leaveRepository, never()).delete(any(EmployeeLeave.class));
        verify(leaveRepository, never()).flush();
        verifyNoInteractions(employeeNotificationService);
    }
}
