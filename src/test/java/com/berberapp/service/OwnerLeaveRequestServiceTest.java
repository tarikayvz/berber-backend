package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import com.berberapp.dto.EmployeeLeaveRequestRejectRequest;
import com.berberapp.dto.EmployeeLeaveRequestResponse;
import com.berberapp.dto.LeaveRequestStatisticsResponse;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.User;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.enums.LeaveType;
import com.berberapp.exception.*;
import com.berberapp.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@ExtendWith(MockitoExtension.class)
class OwnerLeaveRequestServiceTest {
    private static final Long OWNER_ID = 1L;
    private static final Long SHOP_ID = 2L;
    private static final Long EMPLOYEE_ID = 3L;
    private static final Long REQUEST_ID = 4L;
    private static final String EMAIL = "owner@test.com";

    @Mock private EmployeeLeaveRequestRepository leaveRequestRepository;
    @Mock private EmployeeLeaveRepository leaveRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private UserRepository userRepository;
    @Mock private BarberShopRepository barberShopRepository;
    @Mock private EmployeeLeaveValidationService validationService;
    @Mock private EntityManager entityManager;
    @Mock private LeaveRequestNotificationService leaveRequestNotificationService;

    private OwnerLeaveRequestService service;
    private User owner;
    private BarberShop shop;
    private Employee employee;
    private EmployeeLeaveRequest request;
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        service = new OwnerLeaveRequestService(leaveRequestRepository,
                leaveRepository, employeeRepository, userRepository,
                barberShopRepository, validationService, entityManager,
                leaveRequestNotificationService);
        owner = spy(new User());
        owner.setName("Owner");
        owner.setEmail(EMAIL);
        owner.setRole("BARBER_OWNER");
        owner.setActive(true);
        lenient().doReturn(OWNER_ID).when(owner).getId();
        shop = spy(new BarberShop());
        shop.setName("Shop");
        shop.setOwner(owner);
        lenient().doReturn(SHOP_ID).when(shop).getId();
        employee = new Employee();
        employee.setId(EMPLOYEE_ID);
        employee.setName("Employee");
        employee.setBarberShop(shop);
        employee.setActive(true);
        start = LocalDateTime.now(ZoneId.of("Europe/Istanbul")).plusDays(5);
        end = start.plusHours(2);
        request = spy(new EmployeeLeaveRequest());
        lenient().doReturn(REQUEST_ID).when(request).getId();
        request.setEmployee(employee);
        request.setLeaveType(LeaveType.HOURLY_LEAVE);
        request.setStartDateTime(start);
        request.setEndDateTime(end);
        request.setReason("Personal");
        request.setStatus(LeaveRequestStatus.PENDING);
    }

    private void authenticate() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
    }

    private void ownedRequest() {
        when(leaveRequestRepository.findByIdAndEmployeeBarberShopOwnerId(
                REQUEST_ID, OWNER_ID)).thenReturn(Optional.of(request));
    }

    private void lockedRequest() {
        authenticate();
        ownedRequest();
        when(employeeRepository.findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID))
                .thenReturn(Optional.of(employee));
        when(leaveRequestRepository.findByIdAndEmployeeIdForUpdate(REQUEST_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(request));
    }

    private EmployeeLeaveRequestRejectRequest rejection(String reason) {
        EmployeeLeaveRequestRejectRequest dto = new EmployeeLeaveRequestRejectRequest();
        dto.setRejectionReason(reason);
        return dto;
    }

    private void assertNoMutation() {
        verify(leaveRepository, never()).saveAndFlush(any());
        verify(leaveRequestRepository, never()).saveAndFlush(any());
        verifyNoInteractions(leaveRequestNotificationService);
    }

    // Statistics
    @Test void shouldAggregateAllOwnedShops() {
        authenticate();
        when(leaveRequestRepository.countRequestsByOwnerGroupedByStatus(OWNER_ID, null))
                .thenReturn(List.of(new Object[]{LeaveRequestStatus.PENDING, 8L},
                        new Object[]{LeaveRequestStatus.APPROVED, 32L},
                        new Object[]{LeaveRequestStatus.REJECTED, 5L},
                        new Object[]{LeaveRequestStatus.CANCELLED, 3L}));
        var result = service.getLeaveRequestStatistics(null, EMAIL);
        assertAll(() -> assertEquals(48L, result.getTotalRequests()),
                () -> assertEquals(8L, result.getPendingRequests()),
                () -> assertEquals(32L, result.getApprovedRequests()),
                () -> assertEquals(5L, result.getRejectedRequests()),
                () -> assertEquals(3L, result.getCancelledRequests()));
        verifyNoInteractions(barberShopRepository);
    }

    @Test void shouldFilterOwnedShop() {
        authenticate();
        when(barberShopRepository.findByIdAndOwnerId(SHOP_ID, OWNER_ID)).thenReturn(Optional.of(shop));
        when(leaveRequestRepository.countRequestsByOwnerGroupedByStatus(OWNER_ID, SHOP_ID))
                .thenReturn(List.<Object[]>of(new Object[]{LeaveRequestStatus.APPROVED, 2L}));
        assertEquals(2L, service.getLeaveRequestStatistics(SHOP_ID, EMAIL).getApprovedRequests());
        verify(leaveRequestRepository).countRequestsByOwnerGroupedByStatus(OWNER_ID, SHOP_ID);
    }

    @Test void shouldReturnZeroStatistics() {
        authenticate();
        when(leaveRequestRepository.countRequestsByOwnerGroupedByStatus(OWNER_ID, null)).thenReturn(List.of());
        var result = service.getLeaveRequestStatistics(null, EMAIL);
        assertAll(() -> assertEquals(0L, result.getTotalRequests()),
                () -> assertEquals(0L, result.getPendingRequests()),
                () -> assertEquals(0L, result.getApprovedRequests()),
                () -> assertEquals(0L, result.getRejectedRequests()),
                () -> assertEquals(0L, result.getCancelledRequests()));
    }

    @Test void shouldFillMissingStatuses() {
        authenticate();
        when(leaveRequestRepository.countRequestsByOwnerGroupedByStatus(OWNER_ID, null))
                .thenReturn(List.<Object[]>of(new Object[]{LeaveRequestStatus.PENDING, 7L}));
        var result = service.getLeaveRequestStatistics(null, EMAIL);
        assertEquals(7L, result.getTotalRequests());
        assertEquals(7L, result.getPendingRequests());
        assertEquals(0L, result.getApprovedRequests());
        assertEquals(0L, result.getRejectedRequests());
        assertEquals(0L, result.getCancelledRequests());
    }

    @Test void shouldRejectForeignShop() {
        authenticate();
        when(barberShopRepository.findByIdAndOwnerId(99L, OWNER_ID)).thenReturn(Optional.empty());
        assertEquals("SHOP_NOT_FOUND", assertThrows(ResourceNotFoundException.class,
                () -> service.getLeaveRequestStatistics(99L, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository);
    }

    @ParameterizedTest @ValueSource(longs = {0, -1})
    void shouldRejectInvalidShopId(long id) {
        authenticate();
        assertEquals("INVALID_SHOP_ID", assertThrows(BadRequestException.class,
                () -> service.getLeaveRequestStatistics(id, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository, barberShopRepository);
    }

    @Test void shouldRejectInactiveOwner() {
        owner.setActive(false);
        authenticate();
        assertEquals("ACCOUNT_INACTIVE", assertThrows(UnauthorizedException.class,
                () -> service.getLeaveRequestStatistics(null, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository);
    }

    @ParameterizedTest @ValueSource(strings = {"CUSTOMER", "EMPLOYEE", "ADMIN"})
    void shouldRejectWrongRole(String role) {
        owner.setRole(role);
        authenticate();
        assertEquals("OWNER_ROLE_REQUIRED", assertThrows(ForbiddenException.class,
                () -> service.getLeaveRequestStatistics(null, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository);
    }

    @Test void shouldRejectUnknownUser() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        assertEquals("USER_NOT_FOUND", assertThrows(UnauthorizedException.class,
                () -> service.getLeaveRequestStatistics(null, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository);
    }

    @Test void shouldUseAuthenticatedOwnerId() {
        doReturn(77L).when(owner).getId();
        authenticate();
        service.getLeaveRequestStatistics(null, EMAIL);
        verify(leaveRequestRepository).countRequestsByOwnerGroupedByStatus(77L, null);
    }

    @Test void shouldRejectMissingEmail() {
        assertThrows(UnauthorizedException.class, () -> service.getLeaveRequestStatistics(null, null));
        verifyNoInteractions(userRepository, leaveRequestRepository);
    }

    // Listing and tenant scope
    @Test void shouldListOwnedRequests() {
        authenticate();
        when(leaveRequestRepository.findFilteredOwnerRequests(OWNER_ID, null, null, null))
                .thenReturn(List.of(request));
        assertEquals(REQUEST_ID, service.getLeaveRequests(null, null, null, EMAIL).get(0).getId());
    }

    @Test void shouldListPendingRequests() {
        authenticate();
        when(leaveRequestRepository.findFilteredOwnerRequests(OWNER_ID, null, null, LeaveRequestStatus.PENDING))
                .thenReturn(List.of(request));
        assertEquals(1, service.getPendingLeaveRequests(null, null, EMAIL).size());
    }

    @Test void shouldFilterShopEmployeeAndStatus() {
        authenticate();
        when(barberShopRepository.findByIdAndOwnerId(SHOP_ID, OWNER_ID)).thenReturn(Optional.of(shop));
        when(employeeRepository.findByIdAndBarberShopOwnerId(EMPLOYEE_ID, OWNER_ID)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.findFilteredOwnerRequests(OWNER_ID, SHOP_ID, EMPLOYEE_ID, LeaveRequestStatus.PENDING))
                .thenReturn(List.of(request));
        assertEquals(1, service.getLeaveRequests(SHOP_ID, EMPLOYEE_ID, LeaveRequestStatus.PENDING, EMAIL).size());
    }

    @Test void shouldRejectForeignEmployee() {
        authenticate();
        when(employeeRepository.findByIdAndBarberShopOwnerId(99L, OWNER_ID)).thenReturn(Optional.empty());
        assertEquals("EMPLOYEE_NOT_FOUND", assertThrows(ResourceNotFoundException.class,
                () -> service.getLeaveRequests(null, 99L, null, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository);
    }

    @Test void shouldGetOwnedRequest() {
        authenticate();
        ownedRequest();
        assertEquals(REQUEST_ID, service.getLeaveRequestById(REQUEST_ID, EMAIL).getId());
    }

    @Test void shouldHideForeignRequest() {
        authenticate();
        when(leaveRequestRepository.findByIdAndEmployeeBarberShopOwnerId(REQUEST_ID, OWNER_ID)).thenReturn(Optional.empty());
        assertEquals("LEAVE_REQUEST_NOT_FOUND", assertThrows(ResourceNotFoundException.class,
                () -> service.getLeaveRequestById(REQUEST_ID, EMAIL)).getCode());
    }

    @Test void shouldRejectInvalidRequestId() {
        authenticate();
        assertEquals("INVALID_LEAVE_REQUEST_ID", assertThrows(BadRequestException.class,
                () -> service.getLeaveRequestById(0L, EMAIL)).getCode());
        verifyNoInteractions(leaveRequestRepository);
    }

    // Approval
    @Test void shouldApproveAndCreateActualLeave() {
        lockedRequest();
        when(leaveRepository.saveAndFlush(any(EmployeeLeave.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leaveRequestRepository.saveAndFlush(request)).thenReturn(request);
        var result = service.approveLeaveRequest(REQUEST_ID, EMAIL);
        assertEquals(LeaveRequestStatus.APPROVED, result.getStatus());
        assertSame(owner, request.getReviewedBy());
        assertNotNull(request.getReviewedAt());
        assertNull(request.getRejectionReason());
        EmployeeLeave leave = request.getApprovedLeave();
        assertNotNull(leave);
        assertSame(employee, leave.getEmployee());
        assertEquals(start, leave.getStartDateTime());
        assertEquals(end, leave.getEndDateTime());
        assertEquals(request.getLeaveType(), leave.getLeaveType());
        assertEquals(request.getReason(), leave.getReason());
        InOrder order = inOrder(employeeRepository, entityManager, leaveRequestRepository, leaveRepository, leaveRequestNotificationService);
        order.verify(employeeRepository).findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID);
        order.verify(entityManager).refresh(employee, LockModeType.PESSIMISTIC_WRITE);
        order.verify(leaveRequestRepository).findByIdAndEmployeeIdForUpdate(REQUEST_ID, EMPLOYEE_ID);
        order.verify(entityManager).refresh(request, LockModeType.PESSIMISTIC_WRITE);
        order.verify(leaveRepository).saveAndFlush(leave);
        order.verify(leaveRequestRepository).saveAndFlush(request);
        order.verify(leaveRequestNotificationService).notifyRequestApproved(request);
        verify(validationService, times(2)).validateFutureStartDate(start);
    }

    @ParameterizedTest @EnumSource(value = LeaveRequestStatus.class, names = {"APPROVED", "REJECTED", "CANCELLED"})
    void shouldNotApproveTerminalRequest(LeaveRequestStatus status) {
        lockedRequest();
        request.setStatus(status);
        assertEquals("INVALID_LEAVE_REQUEST_TRANSITION", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectInactiveEmployeeApproval() {
        lockedRequest();
        employee.setActive(false);
        doThrow(new BadRequestException("EMPLOYEE_INACTIVE", "Inactive")).when(validationService).validateActiveEmployee(employee);
        assertEquals("EMPLOYEE_INACTIVE", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectExistingApprovedLeave() {
        lockedRequest();
        request.setApprovedLeave(new EmployeeLeave());
        assertEquals("APPROVED_LEAVE_ALREADY_EXISTS", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectInvalidDateRange() {
        lockedRequest();
        doThrow(new BadRequestException("INVALID_LEAVE_DATE", "Invalid date")).when(validationService).validateDateRange(start, end);
        assertEquals("INVALID_LEAVE_DATE_RANGE", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectStartedRequest() {
        lockedRequest();
        doThrow(new BadRequestException("LEAVE_IN_PAST", "Past")).when(validationService).validateFutureStartDate(start);
        assertEquals("LEAVE_REQUEST_ALREADY_STARTED", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectOverlappingLeave() {
        lockedRequest();
        when(validationService.hasOverlappingLeaves(EMPLOYEE_ID, start, end, null)).thenReturn(true);
        assertEquals("OVERLAPPING_EMPLOYEE_LEAVE", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectAppointmentConflict() {
        lockedRequest();
        when(validationService.countConflictingAppointments(EMPLOYEE_ID, start, end)).thenReturn(1);
        assertEquals("LEAVE_APPOINTMENT_CONFLICT", assertThrows(ConflictException.class,
                () -> service.approveLeaveRequest(REQUEST_ID, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectForeignApproval() {
        authenticate();
        when(leaveRequestRepository.findByIdAndEmployeeBarberShopOwnerId(REQUEST_ID, OWNER_ID)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.approveLeaveRequest(REQUEST_ID, EMAIL));
        assertNoMutation();
    }

    // Rejection
    @Test void shouldRejectAndNotifyWithoutCreatingLeave() {
        lockedRequest();
        when(leaveRequestRepository.saveAndFlush(request)).thenReturn(request);
        var result = service.rejectLeaveRequest(REQUEST_ID, rejection("  Not available  "), EMAIL);
        assertEquals(LeaveRequestStatus.REJECTED, result.getStatus());
        assertEquals("Not available", request.getRejectionReason());
        assertSame(owner, request.getReviewedBy());
        assertNotNull(request.getReviewedAt());
        assertNull(request.getApprovedLeave());
        verifyNoInteractions(leaveRepository, validationService);
        InOrder order = inOrder(leaveRequestRepository, leaveRequestNotificationService);
        order.verify(leaveRequestRepository).saveAndFlush(request);
        order.verify(leaveRequestNotificationService).notifyRequestRejected(request);
    }

    @ParameterizedTest @ValueSource(strings = {"", "   "})
    void shouldRejectBlankReason(String reason) {
        authenticate();
        assertEquals("REJECTION_REASON_REQUIRED", assertThrows(BadRequestException.class,
                () -> service.rejectLeaveRequest(REQUEST_ID, rejection(reason), EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectNullBody() {
        authenticate();
        assertEquals("INVALID_REQUEST", assertThrows(BadRequestException.class,
                () -> service.rejectLeaveRequest(REQUEST_ID, null, EMAIL)).getCode());
        assertNoMutation();
    }

    @Test void shouldRejectLongReason() {
        authenticate();
        assertEquals("INVALID_REJECTION_REASON", assertThrows(BadRequestException.class,
                () -> service.rejectLeaveRequest(REQUEST_ID, rejection("x".repeat(1001)), EMAIL)).getCode());
        assertNoMutation();
    }

    @ParameterizedTest @EnumSource(value = LeaveRequestStatus.class, names = {"APPROVED", "REJECTED", "CANCELLED"})
    void shouldNotRejectTerminalRequest(LeaveRequestStatus status) {
        lockedRequest();
        request.setStatus(status);
        assertEquals("INVALID_LEAVE_REQUEST_TRANSITION", assertThrows(ConflictException.class,
                () -> service.rejectLeaveRequest(REQUEST_ID, rejection("Reason"), EMAIL)).getCode());
        assertNoMutation();
    }
}
