package com.berberapp.service;
import com.berberapp.repository.EmployeeLeaveRequestRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.dto.EmployeeLeaveRequest;
import com.berberapp.dto.EmployeeLeaveResponse;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.User;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.repository.EmployeeLeaveRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;
@Service
public class EmployeeLeaveService {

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
    private final EmployeeLeaveValidationService validationService;
    private final EmployeeNotificationService
        employeeNotificationService;

    // ==========================================
    // CONSTRUCTOR

    // ==========================================
    public EmployeeLeaveService(
            EmployeeLeaveRepository leaveRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            EmployeeLeaveValidationService validationService,
            EmployeeNotificationService employeeNotificationService,
            EmployeeLeaveRequestRepository leaveRequestRepository) {
        this.leaveRepository = leaveRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.validationService = validationService;
        this.employeeNotificationService =
                employeeNotificationService;
        this.leaveRequestRepository =
                leaveRequestRepository;
    }

    // ==========================================
    // ISLETME SAHIBINI GETIR

    // ==========================================
    private User getCurrentOwner(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi"));
        if (!"BARBER_OWNER".equals(user.getRole())) {
            throw new ForbiddenException(
                "OWNER_ROLE_REQUIRED",
                "Bu islem icin isletme sahibi olmalisiniz");
        }
        return user;
    }

    // ==========================================
    // ISLETMEYE AIT CALISANI GETIR

    // ==========================================
    private Employee getOwnedEmployee(
            Long employeeId,
            Long ownerId) {
        return employeeRepository
            .findByIdAndBarberShopOwnerId(
                employeeId,
                ownerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "EMPLOYEE_NOT_FOUND",
                    "Calisan bulunamadi"));
    }

    // ==========================================
    // CALISANI KILITLE

    // ==========================================
    private Employee lockOwnedEmployee(
            Long employeeId,
            Long ownerId) {
        return employeeRepository
            .findOwnedEmployeeForUpdate(
                employeeId,
                ownerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "EMPLOYEE_NOT_FOUND",
                    "Calisan bulunamadi"));
    }

    // ==========================================
    // ISLETMEYE AIT IZNI GETIR

    // ==========================================
    private EmployeeLeave getOwnedLeave(
            Long leaveId,
            Long ownerId) {
        return leaveRepository
            .findByIdAndEmployeeBarberShopOwnerId(
                leaveId,
                ownerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "LEAVE_NOT_FOUND",
                    "Izin kaydi bulunamadi"));
    }

    // ==========================================
    // IZIN VE CALISAN ESLESMESINI KONTROL ET

    // ==========================================
    private void validateLeaveEmployee(
            EmployeeLeave leave,
            Long employeeId) {
        if (!leave.getEmployee().getId()
                .equals(employeeId)) {
            throw new ResourceNotFoundException(
                "LEAVE_NOT_FOUND",
                "Bu calisana ait izin kaydi bulunamadi");
        }
    }

    // ==========================================
    // CALISAN AKTIFLIK KONTROLU

    // ==========================================
    private void validateActiveEmployee(
            Employee employee) {
        validationService.validateActiveEmployee(employee);
    }

    // ==========================================
    // IZIN BILGILERINI DOGRULA

    // ==========================================
    private void validateLeave(
            EmployeeLeaveRequest request) {
        if (request == null) {
            throw new BadRequestException("INVALID_REQUEST", "Izin bilgileri zorunludur");
        }
        validationService.validateLeaveDetails(request.getLeaveType(),
                request.getStartDateTime(), request.getEndDateTime(), request.getReason());
    }

    // ==========================================
    // BASLAMIS IZIN KONTROLU

    // ==========================================
    private void validateLeaveNotStarted(
            EmployeeLeave leave) {
        validationService.validateLeaveNotStarted(leave);
    }

    // ==========================================
    // CAKISAN IZINLERI KONTROL ET

    // ==========================================
    private void checkOverlappingLeaves(
            Long employeeId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime,
            Long excludedLeaveId) {
        validationService.checkOverlappingLeaves(employeeId, startDateTime, endDateTime, excludedLeaveId);
    }

    // ==========================================
    // RANDEVU CAKISMALARINI KONTROL ET

    // ==========================================
    private void checkAppointmentConflict(
            Long employeeId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime) {
        validationService.checkAppointmentConflict(employeeId, startDateTime, endDateTime);
    }

    // ==========================================
    // IZIN ACIKLAMASINI NORMALIZE ET

    // ==========================================
    private String normalizeReason(String reason) {
        return reason == null
            ? null
            : reason.trim();
    }

    // ==========================================
    // IZIN DEGISIKLIGINI KONTROL ET

    // ==========================================
    private boolean hasLeaveChanged(
            EmployeeLeave leave,
            EmployeeLeaveRequest request) {
        String requestedReason =
            normalizeReason(
                request.getReason());
        return !Objects.equals(
                    leave.getLeaveType(),
                    request.getLeaveType())
            || !Objects.equals(
                    leave.getStartDateTime(),
                    request.getStartDateTime())
            || !Objects.equals(
                    leave.getEndDateTime(),
                    request.getEndDateTime())
            || !Objects.equals(
                    leave.getReason(),
                    requestedReason);
    }

    // ==========================================
    // REQUEST BILGILERINI ENTITYYE AKTAR

    // ==========================================
    private void applyRequest(
            EmployeeLeave leave,
            EmployeeLeaveRequest request) {
        leave.setLeaveType(
            request.getLeaveType());
        leave.setStartDateTime(
            request.getStartDateTime());
        leave.setEndDateTime(
            request.getEndDateTime());
        leave.setReason(
            normalizeReason(
                request.getReason()));
    }

    // ==========================================
    // IZIN OLUSTUR

    // ==========================================
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveResponse createLeave(
            Long employeeId,
            EmployeeLeaveRequest request,
            String email) {
        User owner = getCurrentOwner(email);
        Employee employee = lockOwnedEmployee(
            employeeId,
            owner.getId());
        validateActiveEmployee(employee);
        validateLeave(request);
        checkOverlappingLeaves(
            employeeId,
            request.getStartDateTime(),
            request.getEndDateTime(),
            null);
        checkAppointmentConflict(
            employeeId,
            request.getStartDateTime(),
            request.getEndDateTime());
        EmployeeLeave leave = new EmployeeLeave();
        leave.setEmployee(employee);
        applyRequest(leave, request);
        EmployeeLeave savedLeave =
            leaveRepository.saveAndFlush(leave);
        // Izin basariyla olusturuldu.
        // Uygun calisan hesabina bildirim gonder.
        employeeNotificationService
            .notifyLeaveCreated(savedLeave);
        return new EmployeeLeaveResponse(savedLeave);
    }

    // ==========================================
    // IZIN GUNCELLE

    // ==========================================
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeLeaveResponse updateLeave(
            Long employeeId,
            Long leaveId,
            EmployeeLeaveRequest request,
            String email) {
        User owner = getCurrentOwner(email);
        Employee employee = lockOwnedEmployee(
            employeeId,
            owner.getId());
        EmployeeLeave leave = getOwnedLeave(
            leaveId,
            owner.getId());
        validateLeaveEmployee(
            leave,
            employeeId);
        validateActiveEmployee(employee);
        validateLeaveNotStarted(leave);
        validateLeave(request);
        checkOverlappingLeaves(
            employeeId,
            request.getStartDateTime(),
            request.getEndDateTime(),
            leaveId);
        checkAppointmentConflict(
            employeeId,
            request.getStartDateTime(),
            request.getEndDateTime());
        // Entity degistirilmeden once
        // eski ve yeni bilgileri karsilastir.
        boolean changed =
            hasLeaveChanged(
                leave,
                request);
        applyRequest(leave, request);
        EmployeeLeave savedLeave =
            leaveRepository.saveAndFlush(leave);
        // Sadece gercek degisiklik varsa bildir.
        if (changed) {
            employeeNotificationService
                .notifyLeaveUpdated(savedLeave);
        }
        return new EmployeeLeaveResponse(savedLeave);
    }
 // ==========================================
 // IZIN SIL
 // ==========================================
 @Transactional(isolation = Isolation.READ_COMMITTED)
 public void deleteLeave(
         Long employeeId,
         Long leaveId,
         String email) {
     User owner = getCurrentOwner(email);
     // 1. Calisan kaydini kilitle.
     lockOwnedEmployee(
             employeeId,
             owner.getId());
     // 2. Izin kaydini getir.
     EmployeeLeave leave = getOwnedLeave(
             leaveId,
             owner.getId());
     // 3. Izinin dogru calisana ait
     // oldugunu kontrol et.
     validateLeaveEmployee(
             leave,
             employeeId);
     // 4. Izinin baslamadigini kontrol et.
     validateLeaveNotStarted(leave);
     // 5. Varsa onaylanan izin talebiyle
     // olan baglantiyi kaldir.
     detachApprovedLeaveRequest(leave);
     // 6. Gercek izin kaydini sil.
     leaveRepository.delete(leave);
     leaveRepository.flush();
     // 7. Calisana bildirim gonder.
     employeeNotificationService
             .notifyLeaveDeleted(leave);
 }

    // ==========================================
    // CALISANIN IZINLERINI LISTELE

    // ==========================================
    @Transactional(readOnly = true)
    public List<EmployeeLeaveResponse> getEmployeeLeaves(
            Long employeeId,
            String email) {
        User owner = getCurrentOwner(email);
        Employee employee = getOwnedEmployee(
            employeeId,
            owner.getId());
        return leaveRepository
            .findByEmployeeIdOrderByStartDateTimeAsc(
                employee.getId())
            .stream()
            .map(EmployeeLeaveResponse::new)
            .toList();
    }

    // ==========================================
    // IZIN DETAYINI GETIR

    // ==========================================
    @Transactional(readOnly = true)
    public EmployeeLeaveResponse getLeaveById(
            Long leaveId,
            String email) {
        User owner = getCurrentOwner(email);
        EmployeeLeave leave = getOwnedLeave(
            leaveId,
            owner.getId());
        return new EmployeeLeaveResponse(leave);
    }
 // ==========================================
 // DETACH APPROVED LEAVE REQUEST
 // ==========================================
 private void detachApprovedLeaveRequest(
         EmployeeLeave leave) {
     leaveRequestRepository
         .findByApprovedLeaveIdForUpdate(leave.getId())
         .ifPresent(request -> {
             if (!request.getEmployee()
                     .getId()
                     .equals(leave.getEmployee().getId())) {
                 throw new ConflictException(
                         "INVALID_LEAVE_REQUEST_RELATION",
                         "Izin ve izin talebi arasindaki "
                         + "calisan baglantisi gecersiz");
             }
             request.setApprovedLeave(null);
             leaveRequestRepository
                     .saveAndFlush(request);
         });
 }
}
