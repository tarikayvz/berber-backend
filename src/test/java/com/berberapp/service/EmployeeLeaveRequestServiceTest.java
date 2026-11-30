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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.berberapp.dto.EmployeeLeaveRequestCreateRequest;
import com.berberapp.dto.EmployeeLeaveRequestUpdateRequest;
import com.berberapp.dto.EmployeeLeaveRequestResponse;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.exception.*;
import com.berberapp.repository.*;
import com.berberapp.security.AuthenticatedUserPrincipal;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeLeaveRequestServiceTest {
    @Mock EmployeeLeaveRequestRepository requests;
    @Mock EmployeeRepository employees;
    @Mock EmployeeLeaveRepository leaves;
    @Mock UserRepository users;
    @Mock EntityManager em;
    @Mock LeaveRequestNotificationService notifications;
    private EmployeeLeaveRequestService service;
    private User user;
    private Employee employee;
    private AuthenticatedUserPrincipal principal;
    private LocalDateTime start, end;
    private EmployeeLeaveRequest existing;
    private static final long USER = 1L, EMPLOYEE = 2L, REQUEST = 3L;
    @BeforeEach void setUp() {
        service = new EmployeeLeaveRequestService(requests, employees, leaves, users, em, notifications);
        user = spy(new User());
        doReturn(USER).when(user).getId();
        user.setEmail("employee@test.com"); user.setRole("EMPLOYEE"); user.setActive(true); user.setPasswordChangeRequired(false);
        principal = new AuthenticatedUserPrincipal(USER, user.getEmail(), "EMPLOYEE", 0L);
        BarberShop shop = spy(new BarberShop()); doReturn(4L).when(shop).getId(); shop.setName("Test shop");
        employee = new Employee(); employee.setId(EMPLOYEE); employee.setName("Test employee"); employee.setActive(true); employee.setUser(user); employee.setBarberShop(shop);
        start = LocalDateTime.now(ZoneId.of("Europe/Istanbul")).plusDays(5).withNano(0); end = start.plusHours(2);
        existing = spy(new EmployeeLeaveRequest()); doReturn(REQUEST).when(existing).getId();
        existing.setEmployee(employee); existing.setLeaveType(LeaveType.ANNUAL_LEAVE); existing.setStartDateTime(start); existing.setEndDateTime(end); existing.setReason("Test"); existing.setStatus(LeaveRequestStatus.PENDING);
        when(users.findById(USER)).thenReturn(Optional.of(user)); when(users.findByIdForUpdate(USER)).thenReturn(Optional.of(user));
        when(employees.findByUserId(USER)).thenReturn(Optional.of(employee)); when(employees.findByUserIdForUpdate(USER)).thenReturn(Optional.of(employee));
        when(requests.findByIdAndEmployeeId(REQUEST, EMPLOYEE)).thenReturn(Optional.of(existing));
        when(requests.findByIdAndEmployeeIdForUpdate(REQUEST, EMPLOYEE)).thenReturn(Optional.of(existing));
        when(requests.saveAndFlush(any(EmployeeLeaveRequest.class))).thenAnswer(i -> i.getArgument(0));
    }
    private EmployeeLeaveRequestCreateRequest create() {
        var r = new EmployeeLeaveRequestCreateRequest(); r.setLeaveType(LeaveType.ANNUAL_LEAVE); r.setStartDateTime(start); r.setEndDateTime(end); r.setReason("Test"); return r;
    }
    private EmployeeLeaveRequestUpdateRequest update() {
        var r = new EmployeeLeaveRequestUpdateRequest(); r.setLeaveType(LeaveType.ANNUAL_LEAVE); r.setStartDateTime(start); r.setEndDateTime(end); r.setReason("Changed"); return r;
    }
    private void failure(Class<? extends BusinessException> type, String code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code, assertThrows(type, action).getCode());
        verify(requests, never()).saveAndFlush(any(EmployeeLeaveRequest.class)); verifyNoInteractions(notifications);
    }
    @Test void createsPendingRequest() { var r = service.createLeaveRequest(create(), principal); assertEquals(LeaveRequestStatus.PENDING, r.getStatus()); assertEquals(EMPLOYEE, r.getEmployeeId()); verify(notifications).notifyRequestCreated(any(EmployeeLeaveRequest.class)); verify(leaves, never()).saveAndFlush(any(EmployeeLeave.class)); }
    @Test void trimsReason() { var r=create(); r.setReason("  Test  "); assertEquals("Test",service.createLeaveRequest(r,principal).getReason()); }
    @ParameterizedTest @ValueSource(strings={"", "   "}) void clearsBlankReason(String reason) { var r=create(); r.setReason(reason); assertNull(service.createLeaveRequest(r,principal).getReason()); }
    @Test void acceptsNullReason() { var r=create(); r.setReason(null); assertNull(service.createLeaveRequest(r,principal).getReason()); }
    @Test void acceptsMaximumReason() { var r=create(); r.setReason("x".repeat(1000)); assertEquals(1000,service.createLeaveRequest(r,principal).getReason().length()); }
    @Test void rejectsNullCreate() { failure(BadRequestException.class,"INVALID_REQUEST",()->service.createLeaveRequest(null,principal)); }
    @ParameterizedTest @ValueSource(strings={"type","start","end","equal","reverse","past","reason"}) void rejectsInvalidCreate(String field) { var r=create(); String code=switch(field) { case "type" -> {r.setLeaveType(null); yield "LEAVE_TYPE_REQUIRED";} case "start" -> {r.setStartDateTime(null); yield "START_DATE_REQUIRED";} case "end" -> {r.setEndDateTime(null); yield "END_DATE_REQUIRED";} case "equal" -> {r.setEndDateTime(start); yield "INVALID_LEAVE_DATE_RANGE";} case "reverse" -> {r.setEndDateTime(start.minusHours(1)); yield "INVALID_LEAVE_DATE_RANGE";} case "past" -> {r.setStartDateTime(start.minusDays(10)); yield "LEAVE_REQUEST_IN_PAST";} default -> {r.setReason("x".repeat(1001)); yield "INVALID_LEAVE_REASON";} }; failure(BadRequestException.class,code,()->service.createLeaveRequest(r,principal)); }
    @Test void rejectsExistingLeave() { when(leaves.findOverlappingLeaves(EMPLOYEE,start,end)).thenReturn(List.of(new EmployeeLeave())); failure(ConflictException.class,"OVERLAPPING_EMPLOYEE_LEAVE",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsPendingOverlap() { when(requests.findOverlappingRequests(EMPLOYEE,start,end,LeaveRequestStatus.PENDING)).thenReturn(List.of(existing)); failure(ConflictException.class,"OVERLAPPING_LEAVE_REQUEST",()->service.createLeaveRequest(create(),principal)); }
    @Test void listsAllOwnRequests() { when(requests.findFilteredEmployeeRequests(EMPLOYEE,null)).thenReturn(List.of(existing)); assertEquals(1,service.getMyLeaveRequests(null,principal).size()); verifyNoInteractions(notifications); }
    @ParameterizedTest @EnumSource(LeaveRequestStatus.class) void filtersByStatus(LeaveRequestStatus status) { existing.setStatus(status); when(requests.findFilteredEmployeeRequests(EMPLOYEE,status)).thenReturn(List.of(existing)); assertEquals(status,service.getMyLeaveRequests(status,principal).get(0).getStatus()); }
    @Test void returnsEmptyList() { assertTrue(service.getMyLeaveRequests(null,principal).isEmpty()); }
    @Test void returnsOwnDetail() { assertEquals(REQUEST,service.getMyLeaveRequestById(REQUEST,principal).getId()); verify(requests).findByIdAndEmployeeId(REQUEST,EMPLOYEE); }
    @Test void rejectsForeignDetail() { failure(ResourceNotFoundException.class,"LEAVE_REQUEST_NOT_FOUND",()->service.getMyLeaveRequestById(99L,principal)); }
    @ParameterizedTest @ValueSource(longs={0,-1}) void rejectsInvalidDetailId(long id) { failure(BadRequestException.class,"INVALID_LEAVE_REQUEST_ID",()->service.getMyLeaveRequestById(id,principal)); }
    @Test void rejectsNullDetailId() { failure(BadRequestException.class,"INVALID_LEAVE_REQUEST_ID",()->service.getMyLeaveRequestById(null,principal)); }
    @Test void updatesReason() { assertEquals("Changed",service.updateLeaveRequest(REQUEST,update(),principal).getReason()); verify(notifications).notifyRequestUpdated(existing); }
    @Test void updatesDatesAndType() { var r=update(); r.setLeaveType(LeaveType.HOURLY_LEAVE); r.setStartDateTime(start.plusDays(1)); r.setEndDateTime(end.plusDays(1)); var result=service.updateLeaveRequest(REQUEST,r,principal); assertEquals(r.getStartDateTime(),result.getStartDateTime()); assertEquals(r.getEndDateTime(),result.getEndDateTime()); assertEquals(LeaveType.HOURLY_LEAVE,result.getLeaveType()); }
    @Test void skipsUnchangedUpdate() { var r=update(); r.setReason(" Test "); assertEquals("Test",service.updateLeaveRequest(REQUEST,r,principal).getReason()); verify(requests,never()).saveAndFlush(any(EmployeeLeaveRequest.class)); verifyNoInteractions(notifications); }
    @Test void clearsReasonOnUpdate() { var r=update(); r.setReason(null); assertNull(service.updateLeaveRequest(REQUEST,r,principal).getReason()); }
    @Test void excludesSelfFromOverlap() { service.updateLeaveRequest(REQUEST,update(),principal); verify(requests).findOverlappingRequestsExcludingId(EMPLOYEE,REQUEST,start,end,LeaveRequestStatus.PENDING); }
    @Test void rejectsUpdateOverlap() { when(requests.findOverlappingRequestsExcludingId(EMPLOYEE,REQUEST,start,end,LeaveRequestStatus.PENDING)).thenReturn(List.of(existing)); failure(ConflictException.class,"OVERLAPPING_LEAVE_REQUEST",()->service.updateLeaveRequest(REQUEST,update(),principal)); }
    @Test void rejectsUpdateExistingLeave() { when(leaves.findOverlappingLeaves(EMPLOYEE,start,end)).thenReturn(List.of(new EmployeeLeave())); failure(ConflictException.class,"OVERLAPPING_EMPLOYEE_LEAVE",()->service.updateLeaveRequest(REQUEST,update(),principal)); }
    @Test void rejectsNullUpdate() { failure(BadRequestException.class,"INVALID_REQUEST",()->service.updateLeaveRequest(REQUEST,null,principal)); }
    @Test void rejectsForeignUpdate() { failure(ResourceNotFoundException.class,"LEAVE_REQUEST_NOT_FOUND",()->service.updateLeaveRequest(99L,update(),principal)); }
    @ParameterizedTest @EnumSource(value=LeaveRequestStatus.class,names={"APPROVED","REJECTED","CANCELLED"}) void rejectsTerminalUpdate(LeaveRequestStatus status) { existing.setStatus(status); failure(ConflictException.class,"LEAVE_REQUEST_NOT_PENDING",()->service.updateLeaveRequest(REQUEST,update(),principal)); }
    @Test void cancelsPending() { var r=service.cancelLeaveRequest(REQUEST,principal); assertEquals(LeaveRequestStatus.CANCELLED,r.getStatus()); assertNotNull(existing.getCancelledAt()); verify(notifications).notifyRequestCancelled(existing); }
    @ParameterizedTest @EnumSource(value=LeaveRequestStatus.class,names={"APPROVED","REJECTED","CANCELLED"}) void rejectsTerminalCancellation(LeaveRequestStatus status) { existing.setStatus(status); failure(ConflictException.class,"INVALID_LEAVE_REQUEST_TRANSITION",()->service.cancelLeaveRequest(REQUEST,principal)); }
    @Test void rejectsForeignCancellation() { failure(ResourceNotFoundException.class,"LEAVE_REQUEST_NOT_FOUND",()->service.cancelLeaveRequest(99L,principal)); }
    @Test void rejectsInvalidCancellationId() { failure(BadRequestException.class,"INVALID_LEAVE_REQUEST_ID",()->service.cancelLeaveRequest(0L,principal)); }
    @Test void cancelsExpiredPending() { existing.setStartDateTime(start.minusDays(10)); existing.setEndDateTime(end.minusDays(10)); assertEquals(LeaveRequestStatus.CANCELLED,service.cancelLeaveRequest(REQUEST,principal).getStatus()); }
    @Test void rejectsNullPrincipal() { failure(UnauthorizedException.class,"INVALID_AUTHENTICATED_USER",()->service.getMyLeaveRequests(null,null)); }
    @Test void rejectsMissingUser() { when(users.findById(USER)).thenReturn(Optional.empty()); failure(UnauthorizedException.class,"USER_NOT_FOUND",()->service.getMyLeaveRequests(null,principal)); }
    @Test void rejectsMissingEmployee() { when(employees.findByUserId(USER)).thenReturn(Optional.empty()); failure(ForbiddenException.class,"EMPLOYEE_NOT_FOUND",()->service.getMyLeaveRequests(null,principal)); }
    @Test void rejectsInactiveAccount() { user.setActive(false); failure(UnauthorizedException.class,"ACCOUNT_INACTIVE",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsWrongRole() { user.setRole("CUSTOMER"); failure(ForbiddenException.class,"EMPLOYEE_ROLE_REQUIRED",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsForcedPasswordChange() { user.setPasswordChangeRequired(true); failure(ForbiddenException.class,"PASSWORD_CHANGE_REQUIRED",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsInactiveEmployee() { employee.setActive(false); failure(ForbiddenException.class,"EMPLOYEE_INACTIVE",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsUnlinkedEmployee() { employee.setUser(null); failure(ForbiddenException.class,"INVALID_EMPLOYEE_ACCOUNT",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsStaleToken() { user.incrementTokenVersion(); failure(UnauthorizedException.class,"INVALID_AUTHENTICATED_USER",()->service.createLeaveRequest(create(),principal)); }
    @Test void rejectsChangedEmail() { user.setEmail("changed@test.com"); failure(UnauthorizedException.class,"INVALID_AUTHENTICATED_USER",()->service.createLeaveRequest(create(),principal)); }
    @Test void locksInOrderOnUpdate() { service.updateLeaveRequest(REQUEST,update(),principal); InOrder order=inOrder(employees,users,em,requests,notifications); order.verify(employees).findByUserIdForUpdate(USER); order.verify(em).refresh(employee,LockModeType.PESSIMISTIC_WRITE); order.verify(users).findByIdForUpdate(USER); order.verify(em).refresh(user,LockModeType.PESSIMISTIC_WRITE); order.verify(requests).findByIdAndEmployeeIdForUpdate(REQUEST,EMPLOYEE); order.verify(em).refresh(existing,LockModeType.PESSIMISTIC_WRITE); order.verify(requests).saveAndFlush(existing); order.verify(notifications).notifyRequestUpdated(existing); }
    @Test void savesBeforeCreateNotification() { service.createLeaveRequest(create(),principal); InOrder order=inOrder(requests,notifications); order.verify(requests).saveAndFlush(any(EmployeeLeaveRequest.class)); order.verify(notifications).notifyRequestCreated(any(EmployeeLeaveRequest.class)); }
    @Test void savesBeforeCancelNotification() { service.cancelLeaveRequest(REQUEST,principal); InOrder order=inOrder(requests,notifications); order.verify(requests).saveAndFlush(existing); order.verify(notifications).notifyRequestCancelled(existing); }
    @Test void readDoesNotLock() { service.getMyLeaveRequestById(REQUEST,principal); verifyNoInteractions(em,notifications); verify(users,never()).findByIdForUpdate(anyLong()); verify(employees,never()).findByUserIdForUpdate(anyLong()); }
}
