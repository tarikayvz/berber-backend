
package com.berberapp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.BarberServiceRequest;
import com.berberapp.dto.BarberServiceResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.UserRepository;

@Service
public class BarberServiceManagement {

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


    private final BarberServiceRepository
        barberServiceRepository;

    private final BarberShopRepository
        barberShopRepository;

    private final UserRepository userRepository;

    private final AppointmentRepository
        appointmentRepository;

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final BigDecimal MAX_PRICE =
        new BigDecimal("99999999.99");

    private static final List<AppointmentStatus>
        BLOCKING_STATUSES =
            List.copyOf(
                AppointmentStatus.blockingStatuses());

    public BarberServiceManagement(
            BarberServiceRepository barberServiceRepository,
            BarberShopRepository barberShopRepository,
            UserRepository userRepository,
            AppointmentRepository appointmentRepository) {

        this.barberServiceRepository =
            barberServiceRepository;

        this.barberShopRepository =
            barberShopRepository;

        this.userRepository =
            userRepository;

        this.appointmentRepository =
            appointmentRepository;
    }

    // ==========================================
    // MEVCUT ISLETME SAHIBINI GETIR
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
    // KULLANICIYA AIT ISLETMEYI GETIR
    // ==========================================

    private BarberShop getOwnedShop(
            Long shopId,
            Long ownerId) {

        return barberShopRepository
            .findByIdAndOwnerId(shopId, ownerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "SHOP_NOT_FOUND",
                    "Isletme bulunamadi"));
    }

    // ==========================================
    // HIZMETI KILITLE
    // ==========================================

    private BarberService lockOwnedService(
            Long serviceId,
            Long ownerId) {

        return barberServiceRepository
            .findOwnedServiceForUpdate(
                serviceId,
                ownerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "SERVICE_NOT_FOUND",
                    "Hizmet bulunamadi"));
    }

    // ==========================================
    // HIZMET BILGILERINI DOGRULA
    // ==========================================

    private void validateRequest(
            BarberServiceRequest request) {

        if (request == null) {

            throw new BadRequestException(
                "INVALID_REQUEST",
                "Hizmet bilgileri zorunludur");
        }

        if (request.getName() == null
                || request.getName().isBlank()) {

            throw new BadRequestException(
                "SERVICE_NAME_REQUIRED",
                "Hizmet adi zorunludur");
        }

        if (request.getName().length() > 255) {

            throw new BadRequestException(
                "INVALID_SERVICE_NAME",
                "Hizmet adi 255 karakteri gecemez");
        }

        if (request.getDescription() != null
                && request.getDescription().length() > 1000) {

            throw new BadRequestException(
                "INVALID_DESCRIPTION",
                "Aciklama 1000 karakteri gecemez");
        }

        BigDecimal price = request.getPrice();

        if (price == null) {

            throw new BadRequestException(
                "INVALID_PRICE",
                "Hizmet fiyati zorunludur");
        }

        if (price.compareTo(BigDecimal.ZERO) < 0) {

            throw new BadRequestException(
                "INVALID_PRICE",
                "Hizmet fiyati negatif olamaz");
        }

        if (price.compareTo(MAX_PRICE) > 0) {

            throw new BadRequestException(
                "INVALID_PRICE",
                "Hizmet fiyati izin verilen siniri asiyor");
        }

        if (price.scale() > 2) {

            throw new BadRequestException(
                "INVALID_PRICE",
                "Hizmet fiyati en fazla iki ondalik basamak icerebilir");
        }

        Integer duration = request.getDurationMinutes();

        if (duration == null
                || duration < 5
                || duration > 480) {

            throw new BadRequestException(
                "INVALID_DURATION",
                "Hizmet suresi 5 ile 480 dakika arasinda olmalidir");
        }
    }

    // ==========================================
    // AKTIF RANDEVULARI KONTROL ET
    // ==========================================

    private void checkActiveAppointments(
            Long serviceId) {

        LocalDateTime now =
            LocalDateTime.now(ZONE_ID);

        List<Appointment> activeAppointments =
            appointmentRepository
                .findActiveFutureAppointmentsByService(
                    serviceId,
                    now,
                    BLOCKING_STATUSES,
                    AppointmentStatus.IN_PROGRESS);

        if (!activeAppointments.isEmpty()) {

            throw new ConflictException(
                "ACTIVE_APPOINTMENTS_EXIST",
                "Hizmete ait "
                    + activeAppointments.size()
                    + " aktif randevu bulunuyor. "
                    + "Hizmet pasif hale getirilemez");
        }
    }

    // ==========================================
    // HIZMET BILGILERINI UYGULA
    // ==========================================

    private void applyRequest(
            BarberService service,
            BarberServiceRequest request) {

        service.setName(
            request.getName().trim());

        service.setDescription(
            request.getDescription() == null
                ? null
                : request.getDescription().trim());

        service.setPrice(
            request.getPrice());

        service.setDurationMinutes(
            request.getDurationMinutes());
    }

    // ==========================================
    // YENI HIZMET OLUSTUR
    // ==========================================

    @Transactional
    public BarberServiceResponse createService(
            Long shopId,
            BarberServiceRequest request,
            String email) {

        User owner = getCurrentOwner(email);

        BarberShop shop = getOwnedShop(
            shopId,
            owner.getId());

        validateRequest(request);

        BarberService service =
            new BarberService();

        service.setBarberShop(shop);

        service.setActive(true);

        applyRequest(service, request);

        BarberService savedService =
            barberServiceRepository
                .saveAndFlush(service);

        audit(owner.getId(), owner.getRole(), AuditAction.SERVICE_CREATED, "BARBER_SERVICE", savedService.getId(), null);
        return new BarberServiceResponse(savedService);
    }

    // ==========================================
    // ISLETME HIZMETLERINI LISTELE
    // ==========================================

    @Transactional(readOnly = true)
    public List<BarberServiceResponse> getServices(
            Long shopId,
            String email) {

        User owner = getCurrentOwner(email);

        BarberShop shop = getOwnedShop(
            shopId,
            owner.getId());

        return barberServiceRepository
            .findByBarberShopId(shop.getId())
            .stream()
            .map(BarberServiceResponse::new)
            .toList();
    }

    // ==========================================
    // HIZMETI GUNCELLE
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BarberServiceResponse updateService(
            Long serviceId,
            BarberServiceRequest request,
            String email) {

        User owner = getCurrentOwner(email);

        BarberService service = lockOwnedService(
            serviceId,
            owner.getId());

        validateRequest(request);

        var oldName = service.getName();
        var oldDescription = service.getDescription();
        var oldPrice = service.getPrice();
        var oldDurationMinutes = service.getDurationMinutes();
        applyRequest(service, request);
        boolean changed = !Objects.equals(oldName, service.getName())
                || !Objects.equals(oldDescription, service.getDescription())
                || (oldPrice == null || oldPrice.compareTo(service.getPrice()) != 0)
                || !Objects.equals(oldDurationMinutes, service.getDurationMinutes());

        BarberService updatedService =
            barberServiceRepository
                .saveAndFlush(service);

        if (changed) {
            audit(owner.getId(), owner.getRole(), AuditAction.SERVICE_UPDATED, "BARBER_SERVICE", updatedService.getId(), null);
        }
        return new BarberServiceResponse(updatedService);
    }

    // ==========================================
    // HIZMETI PASIF HALE GETIR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BarberServiceResponse deactivateService(
            Long serviceId,
            String email) {

        User owner = getCurrentOwner(email);

        BarberService service = lockOwnedService(
            serviceId,
            owner.getId());

        if (!service.isActive()) {

            return new BarberServiceResponse(service);
        }

        checkActiveAppointments(serviceId);

        service.setActive(false);

        BarberService updatedService =
            barberServiceRepository
                .saveAndFlush(service);

        audit(owner.getId(), owner.getRole(), AuditAction.SERVICE_DEACTIVATED, "BARBER_SERVICE", updatedService.getId(), null);
        return new BarberServiceResponse(updatedService);
    }

    // ==========================================
    // HIZMETI AKTIF HALE GETIR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BarberServiceResponse activateService(
            Long serviceId,
            String email) {

        User owner = getCurrentOwner(email);

        BarberService service = lockOwnedService(
            serviceId,
            owner.getId());

        if (service.isActive()) {

            return new BarberServiceResponse(service);
        }

        service.setActive(true);

        BarberService updatedService =
            barberServiceRepository
                .saveAndFlush(service);

        audit(owner.getId(), owner.getRole(), AuditAction.SERVICE_ACTIVATED, "BARBER_SERVICE", updatedService.getId(), null);
        return new BarberServiceResponse(updatedService);
    }
}
