
package com.berberapp.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.BarberShopResponse;
import com.berberapp.dto.BarberShopUpdateRequest;

import com.berberapp.entity.BarberShop;
import com.berberapp.entity.User;

import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

@Service
public class BarberOwnerService {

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


    private final BarberShopRepository
        barberShopRepository;

    private final UserRepository userRepository;

    public BarberOwnerService(
            BarberShopRepository barberShopRepository,
            UserRepository userRepository) {

        this.barberShopRepository = barberShopRepository;
        this.userRepository = userRepository;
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
    // ZORUNLU ALAN KONTROLU
    // ==========================================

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
    // GUNCELLEME BILGILERINI DOGRULA
    // ==========================================

    private void validateRequest(
            BarberShopUpdateRequest request) {

        if (request == null) {

            throw new BadRequestException(
                "INVALID_REQUEST",
                "Isletme bilgileri zorunludur");
        }

        validateRequiredField(
            request.getName(), "Isletme adi", 255);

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

    // ==========================================
    // ISLETME BILGILERINI UYGULA
    // ==========================================

    private void applyRequest(
            BarberShop shop,
            BarberShopUpdateRequest request) {

        shop.setName(
            request.getName().trim());

        shop.setCity(
            request.getCity().trim());

        shop.setDistrict(
            request.getDistrict().trim());

        shop.setAddress(
            request.getAddress().trim());

        shop.setPhone(
            request.getPhone().trim());

        shop.setDescription(
            request.getDescription() == null
                ? null
                : request.getDescription().trim());
    }

    // ==========================================
    // KENDI ISLETMELERIMI GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public List<BarberShopResponse> getMyShops(
            String email) {

        User owner = getCurrentOwner(email);

        return barberShopRepository
            .findByOwnerId(owner.getId())
            .stream()
            .map(BarberShopResponse::new)
            .toList();
    }

    // ==========================================
    // KENDI ISLETMEMI GUNCELLE
    // ==========================================

    @Transactional
    public BarberShopResponse updateMyShop(
            Long shopId,
            BarberShopUpdateRequest request,
            String email) {

        User owner = getCurrentOwner(email);

        BarberShop shop = getOwnedShop(
            shopId,
            owner.getId());

        validateRequest(request);

        var oldName = shop.getName();
        var oldCity = shop.getCity();
        var oldDistrict = shop.getDistrict();
        var oldAddress = shop.getAddress();
        var oldPhone = shop.getPhone();
        var oldDescription = shop.getDescription();
        applyRequest(shop, request);
        boolean changed = !Objects.equals(oldName, shop.getName())
                || !Objects.equals(oldCity, shop.getCity())
                || !Objects.equals(oldDistrict, shop.getDistrict())
                || !Objects.equals(oldAddress, shop.getAddress())
                || !Objects.equals(oldPhone, shop.getPhone())
                || !Objects.equals(oldDescription, shop.getDescription());

        BarberShop updatedShop =
            barberShopRepository.saveAndFlush(shop);

        if (changed) {
            audit(owner.getId(), owner.getRole(), AuditAction.SHOP_UPDATED, "BARBER_SHOP", updatedShop.getId(), null);
        }
        return new BarberShopResponse(updatedShop);
    }
}
