package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.AppointmentResponse;
import com.berberapp.dto.EmployeeAppointmentResponse;

import com.berberapp.entity.Appointment;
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

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class AppointmentStatusService {

    private AuditLogService auditLogService;

    @Autowired
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    private void audit(Long actorId, String role, AuditAction action, String target, Long id, String reason) {
        if (auditLogService != null) {
            auditLogService.recordSuccess(actorId, role, action, target, id, reason);
        }
    }


    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AppointmentRepository appointmentRepository;

    private final UserRepository userRepository;

    private final AppointmentNotificationService
        appointmentNotificationService;

    private final EmployeeRepository employeeRepository;

    private final EntityManager entityManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentStatusService(

            AppointmentRepository appointmentRepository,

            UserRepository userRepository,

            AppointmentNotificationService
                appointmentNotificationService,

            EmployeeRepository employeeRepository,

            EntityManager entityManager) {

        this.appointmentRepository =
            appointmentRepository;

        this.userRepository =
            userRepository;

        this.appointmentNotificationService =
            appointmentNotificationService;

        this.employeeRepository =
            employeeRepository;

        this.entityManager =
            entityManager;
    }

    // ==========================================
    // MEVCUT KULLANICIYI GETIR
    // ==========================================

    private User getCurrentUser(String email) {

        return userRepository.findByEmail(email)
            .orElseThrow(() ->
                new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi"));
    }

    // ==========================================
    // RANDEVUYU KILITLE
    // ==========================================

    private Appointment lockAppointment(
            Long appointmentId) {

        return appointmentRepository
            .findByIdForUpdate(appointmentId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "APPOINTMENT_NOT_FOUND",
                    "Randevu bulunamadi"));
    }

    // ==========================================
    // ISLETME SAHIBININ RANDEVUSUNU GETIR
    // ==========================================

    private Appointment getOwnedAppointment(
            Long appointmentId,
            String email) {

        User owner = getCurrentUser(email);

        if (!"BARBER_OWNER".equals(owner.getRole())) {

            throw new ForbiddenException(
                "OWNER_ROLE_REQUIRED",
                "Bu islem icin isletme sahibi olmalisiniz");
        }

        Appointment appointment =
            lockAppointment(appointmentId);

        User shopOwner =
            appointment.getBarberShop().getOwner();

        if (shopOwner == null
                || !owner.getId().equals(
                    shopOwner.getId())) {

            throw new ResourceNotFoundException(
                "APPOINTMENT_NOT_FOUND",
                "Randevu bulunamadi");
        }

        return appointment;
    }

    // ==========================================
    // MUSTERININ RANDEVUSUNU GETIR
    // ==========================================

    private Appointment getCustomerAppointment(
            Long appointmentId,
            String email) {

        User customer = getCurrentUser(email);

        if (!"CUSTOMER".equals(customer.getRole())) {

            throw new ForbiddenException(
                "CUSTOMER_ROLE_REQUIRED",
                "Bu islem icin musteri olmalisiniz");
        }

        Appointment appointment =
            lockAppointment(appointmentId);

        if (!customer.getId().equals(
                appointment.getCustomer().getId())) {

            throw new ResourceNotFoundException(
                "APPOINTMENT_NOT_FOUND",
                "Randevu bulunamadi");
        }

        return appointment;
    }

    // ==========================================
    // AUTHENTICATED PRINCIPAL DOGRULA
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
                "Kullanici kimligi gecersiz");
        }
    }

    // ==========================================
    // AUTHENTICATED USER KIMLIGINI DOGRULA
    // ==========================================

    private void validateAuthenticatedIdentity(
            User user,
            AuthenticatedUserPrincipal principal) {

        validatePrincipal(principal);

        if (user == null
                || !principal.getUserId().equals(
                    user.getId())
                || !principal.getUsername().equals(
                    user.getEmail())) {

            throw new UnauthorizedException(
                "INVALID_AUTHENTICATED_USER",
                "Kullanici kimligi gecersiz");
        }
    }

    // ==========================================
    // TOKEN VERSION DOGRULA
    // ==========================================

    private void validateTokenVersion(
            User lockedUser,
            AuthenticatedUserPrincipal principal) {

        if (principal.getTokenVersion()
                != lockedUser.getTokenVersion()) {

            throw new UnauthorizedException(
                "TOKEN_VERSION_MISMATCH",
                "Oturum gecersiz. Tekrar giris yapiniz");
        }
    }

    // ==========================================
    // CALISAN HESABINI DOGRULA
    // ==========================================

    private void validateEmployeeAccount(User user) {

        if (!user.isActive()) {

            throw new ForbiddenException(
                "ACCOUNT_INACTIVE",
                "Kullanici hesabi aktif degil");
        }

        if (!"EMPLOYEE".equals(user.getRole())) {

            throw new ForbiddenException(
                "EMPLOYEE_ROLE_REQUIRED",
                "Bu islem icin calisan olmalisiniz");
        }

        if (user.isPasswordChangeRequired()) {

            throw new ForbiddenException(
                "PASSWORD_CHANGE_REQUIRED",
                "Devam etmeden once sifrenizi degistirmelisiniz");
        }
    }

    // ==========================================
    // CALISANI VE HESABINI KILITLE
    // ==========================================

    private Employee lockCurrentEmployee(
            AuthenticatedUserPrincipal principal) {

        // Principal bilgilerini kontrol et.

        validatePrincipal(principal);

        String email =
            principal.getUsername();

        // Mevcut kullaniciyi getir.

        User currentUser =
            getCurrentUser(email);

        // Ilk kimlik ve hesap kontrolleri.

        validateAuthenticatedIdentity(
            currentUser,
            principal);

        validateEmployeeAccount(currentUser);

        // ======================================
        // 1. EMPLOYEE KAYDINI KILITLE
        // ======================================

        Employee employee =
            employeeRepository
                .findByUserIdForUpdate(
                    principal.getUserId())

                .orElseThrow(() ->
                    new ForbiddenException(
                        "EMPLOYEE_ACCOUNT_NOT_LINKED",
                        "Calisan hesabi baglantisi bulunamadi"));

        entityManager.refresh(
            employee,
            LockModeType.PESSIMISTIC_WRITE);

        if (!employee.isActive()) {

            throw new ForbiddenException(
                "EMPLOYEE_INACTIVE",
                "Calisan kaydi aktif degil");
        }

        // ======================================
        // 2. USER KAYDINI KILITLE
        // ======================================

        User lockedUser =
            userRepository
                .findByIdForUpdate(
                    principal.getUserId())

                .orElseThrow(() ->
                    new UnauthorizedException(
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"));

        entityManager.refresh(
            lockedUser,
            LockModeType.PESSIMISTIC_WRITE);

        // ======================================
        // KILIT SONRASI GUVENLIK KONTROLLERI
        // ======================================

        // Kullanici ID ve email bilgilerini
        // guncel veritabani kaydiyla karsilastir.

        validateAuthenticatedIdentity(
            lockedUser,
            principal);

        // JWT tokenVersion bilgisini
        // guncel veritabani kaydiyla karsilastir.

        validateTokenVersion(
            lockedUser,
            principal);

        // Aktiflik, rol ve zorunlu sifre
        // degisikligi kontrollerini tekrar yap.

        validateEmployeeAccount(lockedUser);

        // Employee ve User baglantisini dogrula.

        if (employee.getUser() == null
                || !lockedUser.getId().equals(
                    employee.getUser().getId())) {

            throw new ForbiddenException(
                "EMPLOYEE_ACCOUNT_MISMATCH",
                "Calisan hesap baglantisi gecersiz");
        }

        return employee;
    }

    // ==========================================
    // CALISANIN RANDEVUSUNU KILITLE
    // ==========================================

    private Appointment getEmployeeAppointment(
            Long appointmentId,
            AuthenticatedUserPrincipal principal) {

        Employee employee =
            lockCurrentEmployee(principal);

        if (appointmentId == null
                || appointmentId <= 0) {

            throw new BadRequestException(
                "INVALID_APPOINTMENT_ID",
                "Gecersiz randevu ID");
        }

        // ======================================
        // 3. APPOINTMENT KAYDINI KILITLE
        // ======================================

        Appointment appointment =
            appointmentRepository
                .findByIdAndEmployeeIdForUpdate(
                    appointmentId,
                    employee.getId())

                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "APPOINTMENT_NOT_FOUND",
                        "Randevu bulunamadi"));

        entityManager.refresh(
            appointment,
            LockModeType.PESSIMISTIC_WRITE);

        // Guncel sahiplik bilgisini tekrar kontrol et.

        if (!employee.getId().equals(
                appointment.getEmployee().getId())) {

            throw new ResourceNotFoundException(
                "APPOINTMENT_NOT_FOUND",
                "Randevu bulunamadi");
        }

        return appointment;
    }

    // ==========================================
    // IPTAL VE REDDETME NEDENINI DOGRULA
    // ==========================================

    private void validateReason(String reason) {

        if (reason == null || reason.isBlank()) {

            throw new BadRequestException(
                "REASON_REQUIRED",
                "Islem nedeni zorunludur");
        }

        if (reason.length() > 1000) {

            throw new BadRequestException(
                "INVALID_REASON_LENGTH",
                "Islem nedeni en fazla 1000 karakter olabilir");
        }
    }

    // ==========================================
    // DURUM GECISINI DOGRULA
    // ==========================================

    private void validateTransition(
            Appointment appointment,
            AppointmentStatus targetStatus) {

        AppointmentStatus currentStatus =
            appointment.getStatus();

        if (!currentStatus.canTransitionTo(
                targetStatus)) {

            throw new ConflictException(
                "INVALID_STATUS_TRANSITION",
                currentStatus.name()
                    + " durumundaki randevu "
                    + targetStatus.name()
                    + " durumuna gecirilemez");
        }
    }

    // ==========================================
    // ZAMAN KONTROLLERINI YAP
    // ==========================================

    private void validateTime(
            Appointment appointment,
            AppointmentStatus targetStatus) {

        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);

        LocalDateTime start =
            appointment.getStartDateTime();

        LocalDateTime end =
            appointment.getEndDateTime();

        switch (targetStatus) {

            case CONFIRMED, REJECTED, CANCELLED -> {

                if (!now.isBefore(start)) {

                    throw new ConflictException(
                        "APPOINTMENT_ALREADY_STARTED",
                        "Randevu baslangic zamani gecmis");
                }
            }

            case IN_PROGRESS -> {

                if (now.isBefore(start)) {

                    throw new ConflictException(
                        "APPOINTMENT_NOT_STARTED",
                        "Randevu baslangic saati henuz gelmedi");
                }

                if (!now.isBefore(end)) {

                    throw new ConflictException(
                        "APPOINTMENT_TIME_EXPIRED",
                        "Randevu bitis zamani gecmis");
                }
            }

            case NO_SHOW -> {

                if (now.isBefore(end)) {

                    throw new ConflictException(
                        "APPOINTMENT_NOT_ENDED",
                        "Randevu bitis saati henuz gelmedi");
                }
            }

            case COMPLETED -> {

                // IN_PROGRESS durumundaki randevu
                // tamamlanabilir.
            }

            default -> {

                throw new ConflictException(
                    "INVALID_STATUS_TRANSITION",
                    "Gecersiz randevu durum gecisi");
            }
        }
    }

    // ==========================================
    // ORTAK RANDEVU DURUM DEGISTIRME
    // ==========================================

    private Appointment updateAppointmentStatus(
            Appointment appointment,
            AppointmentStatus targetStatus,
            String reason) {

        validateTransition(
            appointment,
            targetStatus);

        validateTime(
            appointment,
            targetStatus);

        if (targetStatus == AppointmentStatus.CANCELLED
                || targetStatus == AppointmentStatus.REJECTED) {

            validateReason(reason);

            appointment.setCancellationReason(
                reason.trim());
        }

        appointment.setStatus(targetStatus);

        return appointmentRepository
            .saveAndFlush(appointment);
    }

    // ==========================================
    // ISLETME SAHIBI VE MUSTERI RESPONSE
    // ==========================================

    private AppointmentResponse changeStatus(
            Appointment appointment,
            AppointmentStatus targetStatus,
            String reason) {

        Appointment savedAppointment =
            updateAppointmentStatus(
                appointment,
                targetStatus,
                reason);

        return new AppointmentResponse(
            savedAppointment);
    }

    // ==========================================
    // RANDEVUYU ONAYLA
    // ==========================================

    public AppointmentResponse confirmAppointment(
            Long appointmentId,
            String email) {

        Appointment appointment =
            getOwnedAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.CONFIRMED,
                null);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        audit(appointment.getBarberShop().getOwner().getId(), "BARBER_OWNER", AuditAction.APPOINTMENT_CONFIRMED, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // RANDEVUYU REDDET
    // ==========================================

    public AppointmentResponse rejectAppointment(
            Long appointmentId,
            String reason,
            String email) {

        Appointment appointment =
            getOwnedAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.REJECTED,
                reason);

        appointmentNotificationService
            .notifyAppointmentRejected(appointment);

        audit(appointment.getBarberShop().getOwner().getId(), "BARBER_OWNER", AuditAction.APPOINTMENT_REJECTED, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // ISLETME SAHIBI RANDEVUYU IPTAL EDER
    // ==========================================

    public AppointmentResponse cancelByOwner(
            Long appointmentId,
            String reason,
            String email) {

        Appointment appointment =
            getOwnedAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.CANCELLED,
                reason);

        appointmentNotificationService
            .notifyAppointmentCancelledByOwner(
                appointment);

        audit(appointment.getBarberShop().getOwner().getId(), "BARBER_OWNER", AuditAction.APPOINTMENT_CANCELLED, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // MUSTERI RANDEVUYU IPTAL EDER
    // ==========================================

    public AppointmentResponse cancelByCustomer(
            Long appointmentId,
            String reason,
            String email) {

        Appointment appointment =
            getCustomerAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.CANCELLED,
                reason);

        appointmentNotificationService
            .notifyAppointmentCancelledByCustomer(
                appointment);

        audit(appointment.getCustomer().getId(), "CUSTOMER", AuditAction.APPOINTMENT_CANCELLED, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // ISLETME SAHIBI RANDEVUYU BASLATIR
    // ==========================================

    public AppointmentResponse startAppointment(
            Long appointmentId,
            String email) {

        Appointment appointment =
            getOwnedAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.IN_PROGRESS,
                null);

        appointmentNotificationService
            .notifyAppointmentStarted(appointment);

        audit(appointment.getBarberShop().getOwner().getId(), "BARBER_OWNER", AuditAction.APPOINTMENT_STARTED, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // ISLETME SAHIBI RANDEVUYU TAMAMLAR
    // ==========================================

    public AppointmentResponse completeAppointment(
            Long appointmentId,
            String email) {

        Appointment appointment =
            getOwnedAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.COMPLETED,
                null);

        appointmentNotificationService
            .notifyAppointmentCompleted(appointment);

        audit(appointment.getBarberShop().getOwner().getId(), "BARBER_OWNER", AuditAction.APPOINTMENT_COMPLETED, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // ISLETME SAHIBI NO_SHOW ISARETLER
    // ==========================================

    public AppointmentResponse markNoShow(
            Long appointmentId,
            String email) {

        Appointment appointment =
            getOwnedAppointment(
                appointmentId,
                email);

        AppointmentResponse response =
            changeStatus(
                appointment,
                AppointmentStatus.NO_SHOW,
                null);

        appointmentNotificationService
            .notifyAppointmentNoShow(appointment);

        audit(appointment.getBarberShop().getOwner().getId(), "BARBER_OWNER", AuditAction.APPOINTMENT_NO_SHOW, "APPOINTMENT", appointment.getId(), null);
        return response;
    }

    // ==========================================
    // CALISAN RANDEVUYU BASLATIR
    // ==========================================

    public EmployeeAppointmentResponse startByEmployee(
            Long appointmentId,
            AuthenticatedUserPrincipal principal) {

        Appointment appointment =
            getEmployeeAppointment(
                appointmentId,
                principal);

        Appointment savedAppointment =
            updateAppointmentStatus(
                appointment,
                AppointmentStatus.IN_PROGRESS,
                null);

        appointmentNotificationService
            .notifyAppointmentStarted(
                savedAppointment);

        audit(principal.getUserId(), "EMPLOYEE", AuditAction.APPOINTMENT_STARTED, "APPOINTMENT", savedAppointment.getId(), null);
        return new EmployeeAppointmentResponse(
            savedAppointment);
    }

    // ==========================================
    // CALISAN RANDEVUYU TAMAMLAR
    // ==========================================

    public EmployeeAppointmentResponse completeByEmployee(
            Long appointmentId,
            AuthenticatedUserPrincipal principal) {

        Appointment appointment =
            getEmployeeAppointment(
                appointmentId,
                principal);

        Appointment savedAppointment =
            updateAppointmentStatus(
                appointment,
                AppointmentStatus.COMPLETED,
                null);

        appointmentNotificationService
            .notifyAppointmentCompleted(
                savedAppointment);

        audit(principal.getUserId(), "EMPLOYEE", AuditAction.APPOINTMENT_COMPLETED, "APPOINTMENT", savedAppointment.getId(), null);
        return new EmployeeAppointmentResponse(
            savedAppointment);
    }

 // ==========================================
 // CALISAN NO_SHOW ISARETLER
 // ==========================================

 public EmployeeAppointmentResponse markNoShowByEmployee(

         Long appointmentId,

         AuthenticatedUserPrincipal principal) {

     Appointment appointment =
             getEmployeeAppointment(
                 appointmentId,
                 principal);

     Appointment savedAppointment =
             updateAppointmentStatus(
                 appointment,
                 AppointmentStatus.NO_SHOW,
                 null);

     // Calisan islemi kendisi yaptigi icin
     // sadece musteriye bildirim gonder.

     appointmentNotificationService
         .notifyAppointmentNoShow(
             savedAppointment,
             false);

     audit(principal.getUserId(), "EMPLOYEE", AuditAction.APPOINTMENT_NO_SHOW, "APPOINTMENT", savedAppointment.getId(), null);
     return new EmployeeAppointmentResponse(
             savedAppointment);
 }
}