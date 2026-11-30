package com.berberapp.service;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.dto.EmployeeLeaveRequestRejectRequest;
import com.berberapp.dto.EmployeeLeaveRequestResponse;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.User;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeLeaveRequestRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import com.berberapp.dto.LeaveRequestStatisticsResponse;

@Service
public class OwnerLeaveRequestService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================
    private final EmployeeLeaveRequestRepository
            leaveRequestRepository;
    private final EmployeeLeaveRepository
            leaveRepository;
    private final EmployeeRepository
            employeeRepository;
    private final UserRepository
            userRepository;
    private final BarberShopRepository
            barberShopRepository;
    private final EmployeeLeaveValidationService
            validationService;
    private final EntityManager entityManager;
    private final LeaveRequestNotificationService leaveRequestNotificationService;

    // ==========================================
    // CONSTANTS
    // ==========================================
    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");
    private static final int
            MAX_REJECTION_REASON_LENGTH = 1000;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================
    public OwnerLeaveRequestService(
            EmployeeLeaveRequestRepository
                    leaveRequestRepository,
            EmployeeLeaveRepository leaveRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            BarberShopRepository barberShopRepository,
            EmployeeLeaveValidationService validationService,
            EntityManager entityManager,
            LeaveRequestNotificationService leaveRequestNotificationService) {
        this.leaveRequestRepository =
                leaveRequestRepository;
        this.leaveRepository =
                leaveRepository;
        this.employeeRepository =
                employeeRepository;
        this.userRepository =
                userRepository;
        this.barberShopRepository =
                barberShopRepository;
        this.validationService =
                validationService;
        this.entityManager =
                entityManager;
        this.leaveRequestNotificationService = leaveRequestNotificationService;
    }

    // ==========================================
    // GET CURRENT OWNER
    // ==========================================
    private User getCurrentOwner(String email) {
        if (email == null || email.isBlank()) {
            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Gecersiz kullanici oturumu");
        }
        User owner = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                    new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"));
        if (!owner.isActive()) {
            throw new UnauthorizedException(
                    "ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil");
        }
        if (!"BARBER_OWNER".equals(owner.getRole())) {
            throw new ForbiddenException(
                    "OWNER_ROLE_REQUIRED",
                    "Bu islem icin isletme sahibi olmalisiniz");
        }
        return owner;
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
    // VALIDATE FILTERS
    // ==========================================
    private void validateFilters(
            Long shopId,
            Long employeeId,
            Long ownerId) {
        if (shopId != null) {
            if (shopId <= 0) {
                throw new BadRequestException(
                        "INVALID_SHOP_ID",
                        "Gecersiz isletme ID");
            }
            barberShopRepository
                    .findByIdAndOwnerId(
                            shopId,
                            ownerId)
                    .orElseThrow(() ->
                        new ResourceNotFoundException(
                            "SHOP_NOT_FOUND",
                            "Isletme bulunamadi"));
        }
        if (employeeId != null) {
            if (employeeId <= 0) {
                throw new BadRequestException(
                        "INVALID_EMPLOYEE_ID",
                        "Gecersiz calisan ID");
            }
            Employee employee =
                    employeeRepository
                        .findByIdAndBarberShopOwnerId(
                                employeeId,
                                ownerId)
                        .orElseThrow(() ->
                            new ResourceNotFoundException(
                                "EMPLOYEE_NOT_FOUND",
                                "Calisan bulunamadi"));
            if (shopId != null
                    && !employee.getBarberShop()
                            .getId()
                            .equals(shopId)) {
                throw new ResourceNotFoundException(
                        "EMPLOYEE_NOT_FOUND",
                        "Calisan bu isletmede bulunamadi");
            }
        }
    }

    // ==========================================
    // GET OWNED REQUEST
    // ==========================================
    private EmployeeLeaveRequest getOwnedRequest(
            Long requestId,
            Long ownerId) {
        validateRequestId(requestId);
        return leaveRequestRepository
                .findByIdAndEmployeeBarberShopOwnerId(
                        requestId,
                        ownerId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "LEAVE_REQUEST_NOT_FOUND",
                        "Izin talebi bulunamadi"));
    }

    // ==========================================
    // LOCK EMPLOYEE AND REQUEST
    //
    // LOCK ORDER:
    // Employee -> EmployeeLeaveRequest
    // ==========================================
    private EmployeeLeaveRequest lockOwnedRequest(
            Long requestId,
            Long ownerId) {
        EmployeeLeaveRequest initialRequest =
                getOwnedRequest(
                        requestId,
                        ownerId);
        Long employeeId =
                initialRequest.getEmployee().getId();
        Employee employee =
                employeeRepository
                    .findOwnedEmployeeForUpdate(
                            employeeId,
                            ownerId)
                    .orElseThrow(() ->
                        new ResourceNotFoundException(
                            "LEAVE_REQUEST_NOT_FOUND",
                            "Izin talebi bulunamadi"));
        entityManager.refresh(
                employee,
                LockModeType.PESSIMISTIC_WRITE);
        EmployeeLeaveRequest lockedRequest =
                leaveRequestRepository
                    .findByIdAndEmployeeIdForUpdate(
                            requestId,
                            employeeId)
                    .orElseThrow(() ->
                        new ResourceNotFoundException(
                            "LEAVE_REQUEST_NOT_FOUND",
                            "Izin talebi bulunamadi"));
        // Ilk sorguda persistence context'e
        // yuklenen eski verileri yenile.
        entityManager.refresh(
                lockedRequest,
                LockModeType.PESSIMISTIC_WRITE);
        // Kilit alindiktan sonra sahipligi
        // tekrar kontrol et.
        if (!lockedRequest.getEmployee()
                .getId()
                .equals(employeeId)
                || !employee.getBarberShop()
                    .getOwner()
                    .getId()
                    .equals(ownerId)) {
            throw new ResourceNotFoundException(
                    "LEAVE_REQUEST_NOT_FOUND",
                    "Izin talebi bulunamadi");
        }
        return lockedRequest;
    }

    // ==========================================
    // VALIDATE STATUS TRANSITION
    // ==========================================
    private void validateTransition(
            EmployeeLeaveRequest request,
            LeaveRequestStatus targetStatus) {
        if (!request.getStatus()
                .canTransitionTo(targetStatus)) {
            throw new ConflictException(
                    "INVALID_LEAVE_REQUEST_TRANSITION",
                    "Izin talebi mevcut durumundan "
                    + targetStatus
                    + " durumuna gecirilemez");
        }
    }

    // ==========================================
    // VALIDATE EMPLOYEE FOR APPROVAL
    // ==========================================
    private void validateEmployeeForApproval(
            Employee employee) {
        try {
            validationService.validateActiveEmployee(employee);
        } catch (BadRequestException exception) {
            throw new ConflictException(
                    "EMPLOYEE_INACTIVE",
                    "Pasif calisanin izin talebi onaylanamaz");
        }
    }

    // ==========================================
    // VALIDATE APPROVAL DATE
    // ==========================================
    private void validateApprovalDate(
            EmployeeLeaveRequest request) {
        try {
            validationService.validateDateRange(
                    request.getStartDateTime(),
                    request.getEndDateTime());
        } catch (BadRequestException exception) {
            throw new ConflictException(
                    "INVALID_LEAVE_DATE_RANGE",
                    "Izin talebinin tarih araligi gecersiz");
        }
        try {
            validationService.validateFutureStartDate(
                    request.getStartDateTime());
        } catch (BadRequestException exception) {
            throw new ConflictException(
                    "LEAVE_REQUEST_ALREADY_STARTED",
                    "Baslangic tarihi gecmis izin talebi onaylanamaz");
        }
    }

    // ==========================================
    // CHECK EXISTING LEAVE CONFLICT
    // ==========================================
    private void checkExistingLeaveConflict(
            EmployeeLeaveRequest request) {
        if (validationService.hasOverlappingLeaves(
                request.getEmployee().getId(),
                request.getStartDateTime(),
                request.getEndDateTime(),
                null)) {
            throw new ConflictException(
                    "OVERLAPPING_EMPLOYEE_LEAVE",
                    "Izin talebi mevcut bir izinle cakismaktadir");
        }
    }

    // ==========================================
    // CHECK APPOINTMENT CONFLICT
    // ==========================================
    private void checkAppointmentConflict(
            EmployeeLeaveRequest request) {
        if (validationService.countConflictingAppointments(
                request.getEmployee().getId(),
                request.getStartDateTime(),
                request.getEndDateTime()) > 0) {
            throw new ConflictException(
                    "LEAVE_APPOINTMENT_CONFLICT",
                    "Izin talebi aktif randevularla cakismaktadir");
        }
    }

    // ==========================================
    // VALIDATE REJECTION REASON
    // ==========================================
    private String validateRejectionReason(
            EmployeeLeaveRequestRejectRequest request) {
        if (request == null) {
            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Ret bilgileri zorunludur");
        }
        String reason =
                request.getRejectionReason();
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException(
                    "REJECTION_REASON_REQUIRED",
                    "Ret nedeni zorunludur");
        }
        if (reason.length()
                > MAX_REJECTION_REASON_LENGTH) {
            throw new BadRequestException(
                    "INVALID_REJECTION_REASON",
                    "Ret nedeni en fazla "
                    + "1000 karakter olabilir");
        }
        return reason.trim();
    }

    // ==========================================
    // CREATE APPROVED LEAVE
    // ==========================================
    private EmployeeLeave createApprovedLeave(
            EmployeeLeaveRequest request) {
        EmployeeLeave leave =
                new EmployeeLeave();
        leave.setEmployee(
                request.getEmployee());
        leave.setLeaveType(
                request.getLeaveType());
        leave.setStartDateTime(
                request.getStartDateTime());
        leave.setEndDateTime(
                request.getEndDateTime());
        leave.setReason(
                request.getReason());
        return leaveRepository.saveAndFlush(leave);
    }

    // ==========================================
    // GET LEAVE REQUESTS
    // ==========================================
    @Transactional(readOnly = true)
    public List<EmployeeLeaveRequestResponse>
            getLeaveRequests(
                Long shopId,
                Long employeeId,
                LeaveRequestStatus status,
                String email) {
        User owner = getCurrentOwner(email);
        validateFilters(
                shopId,
                employeeId,
                owner.getId());
        return leaveRequestRepository
                .findFilteredOwnerRequests(
                        owner.getId(),
                        shopId,
                        employeeId,
                        status)
                .stream()
                .map(EmployeeLeaveRequestResponse::new)
                .toList();
    }

    // ==========================================
    // GET PENDING LEAVE REQUESTS
    // ==========================================
    @Transactional(readOnly = true)
    public List<EmployeeLeaveRequestResponse>
            getPendingLeaveRequests(
                Long shopId,
                Long employeeId,
                String email) {
        return getLeaveRequests(
                shopId,
                employeeId,
                LeaveRequestStatus.PENDING,
                email);
    }

    // ==========================================
    // GET LEAVE REQUEST BY ID
    // ==========================================
    @Transactional(readOnly = true)
    public EmployeeLeaveRequestResponse
            getLeaveRequestById(
                Long requestId,
                String email) {
        User owner = getCurrentOwner(email);
        EmployeeLeaveRequest request =
                getOwnedRequest(
                        requestId,
                        owner.getId());
        return new EmployeeLeaveRequestResponse(
                request);
    }

    // ==========================================
    // APPROVE LEAVE REQUEST
    // ==========================================
    @Transactional(
            isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveRequestResponse
            approveLeaveRequest(
                Long requestId,
                String email) {
        User owner = getCurrentOwner(email);
        EmployeeLeaveRequest request =
                lockOwnedRequest(
                        requestId,
                        owner.getId());
        validateTransition(
                request,
                LeaveRequestStatus.APPROVED);
        validateEmployeeForApproval(
                request.getEmployee());
        if (request.getApprovedLeave() != null) {
            throw new ConflictException(
                    "APPROVED_LEAVE_ALREADY_EXISTS",
                    "Bu talebe ait izin kaydi zaten bulunuyor");
        }
        validateApprovalDate(request);
        checkExistingLeaveConflict(request);
        checkAppointmentConflict(request);
        // Kontroller tamamlandiktan sonra
        // tarih tekrar dogrulanir.
        validateApprovalDate(request);
        // Gercek izin kaydini olustur.
        EmployeeLeave approvedLeave =
                createApprovedLeave(request);
        // Talebi onayla.
        request.setStatus(
                LeaveRequestStatus.APPROVED);
        request.setReviewedBy(owner);
        request.setReviewedAt(
                LocalDateTime.now(ZONE_ID));
        request.setRejectionReason(null);
        request.setCancelledAt(null);
        request.setApprovedLeave(approvedLeave);
        EmployeeLeaveRequest savedRequest =
                leaveRequestRepository
                    .saveAndFlush(request);
        leaveRequestNotificationService.notifyRequestApproved(savedRequest);
        return new EmployeeLeaveRequestResponse(
                savedRequest);
    }

    // ==========================================
    // REJECT LEAVE REQUEST
    // ==========================================
    @Transactional(
            isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveRequestResponse
            rejectLeaveRequest(
                Long requestId,
                EmployeeLeaveRequestRejectRequest rejectRequest,
                String email) {
        User owner = getCurrentOwner(email);
        String rejectionReason =
                validateRejectionReason(rejectRequest);
        EmployeeLeaveRequest request =
                lockOwnedRequest(
                        requestId,
                        owner.getId());
        validateTransition(
                request,
                LeaveRequestStatus.REJECTED);
        request.setStatus(
                LeaveRequestStatus.REJECTED);
        request.setReviewedBy(owner);
        request.setReviewedAt(
                LocalDateTime.now(ZONE_ID));
        request.setRejectionReason(
                rejectionReason);
        request.setApprovedLeave(null);
        request.setCancelledAt(null);
        EmployeeLeaveRequest savedRequest =
                leaveRequestRepository
                    .saveAndFlush(request);
        leaveRequestNotificationService.notifyRequestRejected(savedRequest);
        return new EmployeeLeaveRequestResponse(
                savedRequest);
    }
 // ==========================================
 // OWNER LEAVE REQUEST STATISTICS
 // ==========================================

 @Transactional(readOnly = true)
 public LeaveRequestStatisticsResponse
         getLeaveRequestStatistics(

                 Long shopId,

                 String email) {

     User owner = getCurrentOwner(email);

     validateFilters(
             shopId,
             null,
             owner.getId()
     );

     return LeaveRequestStatisticsResponse
             .fromGroupedResults(
                     leaveRequestRepository
                         .countRequestsByOwnerGroupedByStatus(
                                 owner.getId(),
                                 shopId
                         )
             );
 }
}
