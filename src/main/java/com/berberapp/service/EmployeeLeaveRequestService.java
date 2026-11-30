package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeLeaveRequestCreateRequest;
import com.berberapp.dto.EmployeeLeaveRequestUpdateRequest;
import com.berberapp.dto.EmployeeLeaveRequestResponse;

import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.User;

import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.enums.LeaveType;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeLeaveRequestRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.AuthenticatedUserPrincipal;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
public class EmployeeLeaveRequestService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeLeaveRequestRepository
            leaveRequestRepository;

    private final EmployeeRepository employeeRepository;

    private final EmployeeLeaveRepository leaveRepository;

    private final UserRepository userRepository;

    private final EntityManager entityManager;

    private final LeaveRequestNotificationService leaveRequestNotificationService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final int MAX_REASON_LENGTH = 1000;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveRequestService(

            EmployeeLeaveRequestRepository
                    leaveRequestRepository,

            EmployeeRepository employeeRepository,

            EmployeeLeaveRepository leaveRepository,

            UserRepository userRepository,

            EntityManager entityManager,
            LeaveRequestNotificationService leaveRequestNotificationService) {

        this.leaveRequestRepository =
                leaveRequestRepository;

        this.employeeRepository =
                employeeRepository;

        this.leaveRepository =
                leaveRepository;

        this.userRepository =
                userRepository;

        this.entityManager =
                entityManager;

        this.leaveRequestNotificationService = leaveRequestNotificationService;
    }

    // ==========================================
    // VALIDATE AUTHENTICATED PRINCIPAL
    // ==========================================

    private void validatePrincipal(
            AuthenticatedUserPrincipal principal) {

        if (principal == null
                || principal.getUserId() == null
                || principal.getUserId() <= 0
                || principal.getUsername() == null
                || principal.getUsername().isBlank()
                || principal.getTokenVersion() < 0) {

            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Gecersiz kullanici oturumu");
        }
    }

    // ==========================================
    // VALIDATE EMPLOYEE ACCOUNT
    // ==========================================

    private void validateAccount(

            User account,

            AuthenticatedUserPrincipal principal) {

        if (!account.getId()
                .equals(principal.getUserId())

                || !Objects.equals(
                        account.getEmail(),
                        principal.getUsername())

                || account.getTokenVersion()
                    != principal.getTokenVersion()) {

            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Kullanici oturumu gecersiz");
        }

        if (!account.isActive()) {

            throw new UnauthorizedException(
                    "ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil");
        }

        if (!"EMPLOYEE".equals(account.getRole())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ROLE_REQUIRED",
                    "Bu islem icin calisan olmalisiniz");
        }

        if (account.isPasswordChangeRequired()) {

            throw new ForbiddenException(
                    "PASSWORD_CHANGE_REQUIRED",
                    "Once sifrenizi degistirmelisiniz");
        }
    }

    // ==========================================
    // VALIDATE EMPLOYEE
    // ==========================================

    private void validateEmployee(

            Employee employee,

            User account) {

        if (!employee.isActive()) {

            throw new ForbiddenException(
                    "EMPLOYEE_INACTIVE",
                    "Calisan kaydi aktif degil");
        }

        if (employee.getUser() == null

                || !employee.getUser()
                    .getId()
                    .equals(account.getId())) {

            throw new ForbiddenException(
                    "INVALID_EMPLOYEE_ACCOUNT",
                    "Calisan hesap baglantisi gecersiz");
        }
    }

    // ==========================================
    // GET CURRENT EMPLOYEE - READ ONLY
    // ==========================================

    private Employee getCurrentEmployee(
            AuthenticatedUserPrincipal principal) {

        validatePrincipal(principal);

        User account = userRepository
                .findById(principal.getUserId())
                .orElseThrow(() ->
                    new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"));

        validateAccount(account, principal);

        Employee employee = employeeRepository
                .findByUserId(account.getId())
                .orElseThrow(() ->
                    new ForbiddenException(
                        "EMPLOYEE_NOT_FOUND",
                        "Calisan kaydi bulunamadi"));

        validateEmployee(employee, account);

        return employee;
    }

    // ==========================================
    // LOCK CURRENT EMPLOYEE
    //
    // LOCK ORDER:
    // Employee -> User
    // ==========================================

    private Employee lockCurrentEmployee(
            AuthenticatedUserPrincipal principal) {

        validatePrincipal(principal);

        Employee employee = employeeRepository
                .findByUserIdForUpdate(
                        principal.getUserId())
                .orElseThrow(() ->
                    new ForbiddenException(
                        "EMPLOYEE_NOT_FOUND",
                        "Calisan kaydi bulunamadi"));

        entityManager.refresh(
                employee,
                LockModeType.PESSIMISTIC_WRITE);

        User account = userRepository
                .findByIdForUpdate(
                        principal.getUserId())
                .orElseThrow(() ->
                    new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"));

        entityManager.refresh(
                account,
                LockModeType.PESSIMISTIC_WRITE);

        validateAccount(account, principal);

        validateEmployee(employee, account);

        return employee;
    }

    // ==========================================
    // VALIDATE REQUEST ID
    // ==========================================

    private void validateRequestId(Long requestId) {

        if (requestId == null || requestId <= 0) {

            throw new BadRequestException(
                    "INVALID_LEAVE_REQUEST_ID",
                    "Gecersiz izin talebi ID");
        }
    }

    // ==========================================
    // GET OWN REQUEST
    // ==========================================

    private EmployeeLeaveRequest getOwnRequest(

            Long requestId,

            Long employeeId) {

        validateRequestId(requestId);

        return leaveRequestRepository
                .findByIdAndEmployeeId(
                        requestId,
                        employeeId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "LEAVE_REQUEST_NOT_FOUND",
                        "Izin talebi bulunamadi"));
    }

    // ==========================================
    // LOCK OWN REQUEST
    // ==========================================

    private EmployeeLeaveRequest lockOwnRequest(

            Long requestId,

            Long employeeId) {

        validateRequestId(requestId);

        EmployeeLeaveRequest request =
                leaveRequestRepository
                    .findByIdAndEmployeeIdForUpdate(
                            requestId,
                            employeeId)
                    .orElseThrow(() ->
                        new ResourceNotFoundException(
                            "LEAVE_REQUEST_NOT_FOUND",
                            "Izin talebi bulunamadi"));

        entityManager.refresh(
                request,
                LockModeType.PESSIMISTIC_WRITE);

        return request;
    }

    // ==========================================
    // VALIDATE PENDING STATUS
    // ==========================================

    private void validatePendingStatus(
            EmployeeLeaveRequest request) {

        if (!request.getStatus().isPending()) {

            throw new ConflictException(
                    "LEAVE_REQUEST_NOT_PENDING",
                    "Sadece bekleyen izin talepleri "
                    + "degistirilebilir");
        }
    }

    // ==========================================
    // VALIDATE LEAVE INFORMATION
    // ==========================================

    private void validateLeaveInformation(

            LeaveType leaveType,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime,

            String reason) {

        if (leaveType == null) {

            throw new BadRequestException(
                    "LEAVE_TYPE_REQUIRED",
                    "Izin turu zorunludur");
        }

        if (startDateTime == null) {

            throw new BadRequestException(
                    "START_DATE_REQUIRED",
                    "Baslangic tarihi zorunludur");
        }

        if (endDateTime == null) {

            throw new BadRequestException(
                    "END_DATE_REQUIRED",
                    "Bitis tarihi zorunludur");
        }

        if (!endDateTime.isAfter(startDateTime)) {

            throw new BadRequestException(
                    "INVALID_LEAVE_DATE_RANGE",
                    "Bitis tarihi baslangic "
                    + "tarihinden sonra olmalidir");
        }

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        if (!startDateTime.isAfter(now)) {

            throw new BadRequestException(
                    "LEAVE_REQUEST_IN_PAST",
                    "Gecmis zamana izin talep edilemez");
        }

        if (reason != null
                && reason.length() > MAX_REASON_LENGTH) {

            throw new BadRequestException(
                    "INVALID_LEAVE_REASON",
                    "Izin nedeni en fazla "
                    + "1000 karakter olabilir");
        }
    }

    // ==========================================
    // NORMALIZE REASON
    // ==========================================

    private String normalizeReason(String reason) {

        if (reason == null || reason.isBlank()) {

            return null;
        }

        return reason.trim();
    }

    // ==========================================
    // CHECK EXISTING LEAVE CONFLICT
    // ==========================================

    private void checkExistingLeaveConflict(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime) {

        boolean overlappingLeaveExists =
                !leaveRepository
                    .findOverlappingLeaves(
                            employeeId,
                            startDateTime,
                            endDateTime)
                    .isEmpty();

        if (overlappingLeaveExists) {

            throw new ConflictException(
                    "OVERLAPPING_EMPLOYEE_LEAVE",
                    "Belirtilen tarih araliginda "
                    + "mevcut bir izniniz bulunuyor");
        }
    }

    // ==========================================
    // CHECK PENDING REQUEST CONFLICT
    // ==========================================

    private void checkPendingRequestConflict(

            Long employeeId,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime,

            Long excludedRequestId) {

        List<EmployeeLeaveRequest> overlappingRequests;

        if (excludedRequestId == null) {

            overlappingRequests =
                    leaveRequestRepository
                        .findOverlappingRequests(
                            employeeId,
                            startDateTime,
                            endDateTime,
                            LeaveRequestStatus.PENDING);

        } else {

            overlappingRequests =
                    leaveRequestRepository
                        .findOverlappingRequestsExcludingId(
                            employeeId,
                            excludedRequestId,
                            startDateTime,
                            endDateTime,
                            LeaveRequestStatus.PENDING);
        }

        if (!overlappingRequests.isEmpty()) {

            throw new ConflictException(
                    "OVERLAPPING_LEAVE_REQUEST",
                    "Belirtilen tarih araliginda "
                    + "bekleyen bir izin talebiniz bulunuyor");
        }
    }

    // ==========================================
    // CHECK WHETHER REQUEST HAS CHANGED
    // ==========================================

    private boolean hasRequestChanged(

            EmployeeLeaveRequest existingRequest,

            EmployeeLeaveRequestUpdateRequest request) {

        return existingRequest.getLeaveType()
                    != request.getLeaveType()

                || !Objects.equals(
                    existingRequest.getStartDateTime(),
                    request.getStartDateTime())

                || !Objects.equals(
                    existingRequest.getEndDateTime(),
                    request.getEndDateTime())

                || !Objects.equals(
                    existingRequest.getReason(),
                    normalizeReason(request.getReason()));
    }

    // ==========================================
    // CREATE LEAVE REQUEST
    // ==========================================

    @Transactional(
            isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveRequestResponse createLeaveRequest(

            EmployeeLeaveRequestCreateRequest request,

            AuthenticatedUserPrincipal principal) {

        if (request == null) {

            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Izin talebi bilgileri zorunludur");
        }

        Employee employee =
                lockCurrentEmployee(principal);

        validateLeaveInformation(
                request.getLeaveType(),
                request.getStartDateTime(),
                request.getEndDateTime(),
                request.getReason());

        checkExistingLeaveConflict(
                employee.getId(),
                request.getStartDateTime(),
                request.getEndDateTime());

        checkPendingRequestConflict(
                employee.getId(),
                request.getStartDateTime(),
                request.getEndDateTime(),
                null);

        EmployeeLeaveRequest leaveRequest =
                new EmployeeLeaveRequest();

        leaveRequest.setEmployee(employee);

        leaveRequest.setLeaveType(
                request.getLeaveType());

        leaveRequest.setStartDateTime(
                request.getStartDateTime());

        leaveRequest.setEndDateTime(
                request.getEndDateTime());

        leaveRequest.setReason(
                normalizeReason(request.getReason()));

        leaveRequest.setStatus(
                LeaveRequestStatus.PENDING);

        EmployeeLeaveRequest savedRequest =
                leaveRequestRepository
                    .saveAndFlush(leaveRequest);

        leaveRequestNotificationService.notifyRequestCreated(savedRequest);

        return new EmployeeLeaveRequestResponse(
                savedRequest);
    }

    // ==========================================
    // GET MY LEAVE REQUESTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<EmployeeLeaveRequestResponse>
            getMyLeaveRequests(

                LeaveRequestStatus status,

                AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        return leaveRequestRepository
                .findFilteredEmployeeRequests(
                        employee.getId(),
                        status)
                .stream()
                .map(EmployeeLeaveRequestResponse::new)
                .toList();
    }

    // ==========================================
    // GET MY LEAVE REQUEST BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public EmployeeLeaveRequestResponse
            getMyLeaveRequestById(

                Long requestId,

                AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        EmployeeLeaveRequest request =
                getOwnRequest(
                        requestId,
                        employee.getId());

        return new EmployeeLeaveRequestResponse(
                request);
    }

    // ==========================================
    // UPDATE LEAVE REQUEST
    // ==========================================

    @Transactional(
            isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveRequestResponse updateLeaveRequest(

            Long requestId,

            EmployeeLeaveRequestUpdateRequest request,

            AuthenticatedUserPrincipal principal) {

        validateRequestId(requestId);

        if (request == null) {

            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Izin talebi bilgileri zorunludur");
        }

        Employee employee =
                lockCurrentEmployee(principal);

        EmployeeLeaveRequest existingRequest =
                lockOwnRequest(
                        requestId,
                        employee.getId());

        validatePendingStatus(existingRequest);

        validateLeaveInformation(
                request.getLeaveType(),
                request.getStartDateTime(),
                request.getEndDateTime(),
                request.getReason());

        checkExistingLeaveConflict(
                employee.getId(),
                request.getStartDateTime(),
                request.getEndDateTime());

        checkPendingRequestConflict(
                employee.getId(),
                request.getStartDateTime(),
                request.getEndDateTime(),
                existingRequest.getId());

        // Ayni bilgiler gonderildiyse
        // gereksiz UPDATE islemi yapma.

        if (!hasRequestChanged(
                existingRequest,
                request)) {

            return new EmployeeLeaveRequestResponse(
                    existingRequest);
        }

        existingRequest.setLeaveType(
                request.getLeaveType());

        existingRequest.setStartDateTime(
                request.getStartDateTime());

        existingRequest.setEndDateTime(
                request.getEndDateTime());

        existingRequest.setReason(
                normalizeReason(request.getReason()));

        EmployeeLeaveRequest savedRequest =
                leaveRequestRepository
                    .saveAndFlush(existingRequest);

        leaveRequestNotificationService.notifyRequestUpdated(savedRequest);

        return new EmployeeLeaveRequestResponse(
                savedRequest);
    }

    // ==========================================
    // CANCEL LEAVE REQUEST
    // ==========================================

    @Transactional(
            isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveRequestResponse cancelLeaveRequest(

            Long requestId,

            AuthenticatedUserPrincipal principal) {

        validateRequestId(requestId);

        Employee employee =
                lockCurrentEmployee(principal);

        EmployeeLeaveRequest request =
                lockOwnRequest(
                        requestId,
                        employee.getId());

        if (!request.getStatus().canTransitionTo(
                LeaveRequestStatus.CANCELLED)) {

            throw new ConflictException(
                    "INVALID_LEAVE_REQUEST_TRANSITION",
                    "Bu izin talebi iptal edilemez");
        }

        request.setStatus(
                LeaveRequestStatus.CANCELLED);

        request.setCancelledAt(
                LocalDateTime.now(ZONE_ID));

        EmployeeLeaveRequest savedRequest =
                leaveRequestRepository
                    .saveAndFlush(request);

        leaveRequestNotificationService.notifyRequestCancelled(savedRequest);

        return new EmployeeLeaveRequestResponse(
                savedRequest);
    }
}
