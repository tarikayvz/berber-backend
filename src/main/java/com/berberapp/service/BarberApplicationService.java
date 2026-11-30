package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;
import com.berberapp.security.AuthenticatedUserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.BarberApplicationRequest;

import com.berberapp.entity.BarberApplication;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.User;

import com.berberapp.enums.ApplicationStatus;

import com.berberapp.repository.BarberApplicationRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

@Service
public class BarberApplicationService {

    private AuditLogService auditLogService;

    private Long adminActorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal
                && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            return principal.getUserId();
        }
        return null;
    }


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

    private final BarberApplicationRepository
        applicationRepository;

    private final UserRepository userRepository;

    private final BarberShopRepository
        barberShopRepository;

    private final BarberApplicationNotificationService
        barberApplicationNotificationService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberApplicationService(

            BarberApplicationRepository applicationRepository,

            UserRepository userRepository,

            BarberShopRepository barberShopRepository,

            BarberApplicationNotificationService
                barberApplicationNotificationService) {

        this.applicationRepository =
            applicationRepository;

        this.userRepository =
            userRepository;

        this.barberShopRepository =
            barberShopRepository;

        this.barberApplicationNotificationService =
            barberApplicationNotificationService;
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
    // KULLANICIYI KILITLE
    // ==========================================

    private User lockUser(String email) {

        return userRepository.findByEmailForUpdate(email)
            .orElseThrow(() ->
                new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi"));
    }

    // ==========================================
    // BASVURUYU KILITLE
    // ==========================================

    private BarberApplication lockApplication(Long id) {

        return applicationRepository
            .findByIdForUpdate(id)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "APPLICATION_NOT_FOUND",
                    "Basvuru bulunamadi"));
    }

    // ==========================================
    // BASVURU DURUMUNU KONTROL ET
    // ==========================================

    private void validatePendingApplication(
            BarberApplication application) {

        if (application.getStatus()
                != ApplicationStatus.PENDING) {

            throw new ConflictException(
                "APPLICATION_ALREADY_REVIEWED",
                "Bu basvuru daha once degerlendirilmis");
        }
    }

    // ==========================================
    // BASVURU BILGILERINI DOGRULA
    // ==========================================

    private void validateRequest(
            BarberApplicationRequest request) {

        if (request == null) {

            throw new BadRequestException(
                "INVALID_REQUEST",
                "Basvuru bilgileri zorunludur");
        }

        validateRequiredField(
            request.getShopName(), "Isletme adi", 255);

        validateRequiredField(
            request.getCity(), "Sehir", 255);

        validateRequiredField(
            request.getDistrict(), "Ilce", 255);

        validateRequiredField(
            request.getAddress(), "Adres", 255);

        validateRequiredField(
            request.getPhone(), "Telefon", 30);

        if (request.getDescription() != null
                && request.getDescription().length() > 1000) {

            throw new BadRequestException(
                "INVALID_DESCRIPTION",
                "Aciklama 1000 karakteri gecemez");
        }
    }

    private void validateRequiredField(
            String value,
            String fieldName,
            int maxLength) {

        if (value == null || value.isBlank()) {

            throw new BadRequestException(
                "REQUIRED_FIELD",
                fieldName + " zorunludur");
        }

        if (value.length() > maxLength) {

            throw new BadRequestException(
                "INVALID_FIELD_LENGTH",
                fieldName + " cok uzun");
        }
    }

    // ==========================================
    // YENI BASVURU OLUSTUR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BarberApplication createApplication(
            BarberApplicationRequest request,
            String email) {

        validateRequest(request);

        User user = lockUser(email);

        if (!"CUSTOMER".equals(user.getRole())) {

            throw new ForbiddenException(
                "APPLICATION_NOT_ALLOWED",
                "Sadece musteriler basvuru yapabilir");
        }

        boolean pendingExists =
            applicationRepository
                .existsByUserIdAndStatus(
                    user.getId(),
                    ApplicationStatus.PENDING);

        if (pendingExists) {

            throw new ConflictException(
                "APPLICATION_ALREADY_PENDING",
                "Zaten bekleyen bir basvurunuz var");
        }

        BarberApplication application =
            new BarberApplication();

        application.setUser(user);

        application.setShopName(
            request.getShopName().trim());

        application.setCity(
            request.getCity().trim());

        application.setDistrict(
            request.getDistrict().trim());

        application.setAddress(
            request.getAddress().trim());

        application.setPhone(
            request.getPhone().trim());

        application.setDescription(
            request.getDescription() == null
                ? null
                : request.getDescription().trim());

        application.setStatus(
            ApplicationStatus.PENDING);

        // ==========================================
        // BASVURUYU KAYDET
        // ==========================================

        BarberApplication savedApplication =
            applicationRepository
                .saveAndFlush(application);

        // ==========================================
        // YENI: ADMINLERE BILDIRIM OLUSTUR
        // ==========================================

        barberApplicationNotificationService
            .notifyApplicationCreated(savedApplication);

        audit(user.getId(), user.getRole(), AuditAction.APPLICATION_CREATED, "BARBER_APPLICATION", savedApplication.getId(), null);
        return savedApplication;
    }

    // ==========================================
    // KULLANICININ BASVURULARINI GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public List<BarberApplication> getMyApplications(
            String email) {

        User user = getCurrentUser(email);

        return applicationRepository
            .findByUserId(user.getId());
    }

    // ==========================================
    // TUM BASVURULARI GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public List<BarberApplication> getAllApplications() {

        return applicationRepository.findAll();
    }

    // ==========================================
    // BEKLEYEN BASVURULARI GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public List<BarberApplication> getPendingApplications() {

        return applicationRepository.findByStatus(
            ApplicationStatus.PENDING);
    }

    // ==========================================
    // BASVURUYU ONAYLA
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BarberApplication approveApplication(Long id) {

        BarberApplication application =
            lockApplication(id);

        validatePendingApplication(application);

        User user = lockUser(
            application.getUser().getEmail());

        if (!"CUSTOMER".equals(user.getRole())) {

            throw new ConflictException(
                "INVALID_APPLICANT_ROLE",
                "Kullanici artik isletme basvurusu icin uygun degil");
        }

        application.setStatus(
            ApplicationStatus.APPROVED);

        application.setReviewedAt(
            LocalDateTime.now(ZONE_ID));

        application.setRejectionReason(null);

        // ==========================================
        // KULLANICI ROLUNU GUNCELLE
        // ==========================================

        user.setRole("BARBER_OWNER");

        userRepository.save(user);

        // ==========================================
        // YENI ISLETME OLUSTUR
        // ==========================================

        BarberShop shop = new BarberShop();

        shop.setName(application.getShopName());

        shop.setCity(application.getCity());

        shop.setDistrict(application.getDistrict());

        shop.setAddress(application.getAddress());

        shop.setPhone(application.getPhone());

        shop.setDescription(
            application.getDescription());

        shop.setOwner(user);

        barberShopRepository.save(shop);

        // ==========================================
        // BASVURUYU KAYDET
        // ==========================================

        BarberApplication savedApplication =
            applicationRepository
                .saveAndFlush(application);

        // ==========================================
        // YENI: BASVURU SAHIBINE ONAY BILDIRIMI
        // ==========================================

        barberApplicationNotificationService
            .notifyApplicationApproved(savedApplication);

        audit(adminActorId(), "ADMIN", AuditAction.APPLICATION_APPROVED, "BARBER_APPLICATION", savedApplication.getId(), null);
        return savedApplication;
    }

    // ==========================================
    // BASVURUYU REDDET
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BarberApplication rejectApplication(
            Long id,
            String reason) {

        if (reason == null || reason.isBlank()) {

            throw new BadRequestException(
                "REJECTION_REASON_REQUIRED",
                "Ret nedeni zorunludur");
        }

        if (reason.trim().length() > 255) {

            throw new BadRequestException(
                "INVALID_REJECTION_REASON",
                "Ret nedeni 255 karakteri gecemez");
        }

        BarberApplication application =
            lockApplication(id);

        validatePendingApplication(application);

        application.setStatus(
            ApplicationStatus.REJECTED);

        application.setReviewedAt(
            LocalDateTime.now(ZONE_ID));

        application.setRejectionReason(
            reason.trim());

        // ==========================================
        // BASVURUYU KAYDET
        // ==========================================

        BarberApplication savedApplication =
            applicationRepository
                .saveAndFlush(application);

        // ==========================================
        // YENI: BASVURU SAHIBINE RET BILDIRIMI
        // ==========================================

        barberApplicationNotificationService
            .notifyApplicationRejected(savedApplication);

        audit(adminActorId(), "ADMIN", AuditAction.APPLICATION_REJECTED, "BARBER_APPLICATION", savedApplication.getId(), null);
        return savedApplication;
    }
}