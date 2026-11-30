package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeRequest;
import com.berberapp.dto.EmployeeResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

@Service
public class EmployeeService {

    private AuditLogService auditLogService;

    @Autowired
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    private void audit(User actor, AuditAction action, String targetType, Long targetId) {
        if (auditLogService != null) {
            auditLogService.recordSuccess(actor.getId(), actor.getRole(), action,
                    targetType, targetId, null);
        }
    }


    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final List<AppointmentStatus>
        BLOCKING_STATUSES =
            List.copyOf(
                AppointmentStatus.blockingStatuses());

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeRepository employeeRepository;

    private final BarberShopRepository barberShopRepository;

    private final UserRepository userRepository;

    private final AppointmentRepository appointmentRepository;

    private final EntityManager entityManager;

    private final EmployeeNotificationService
        employeeNotificationService;

    private final SessionRevocationService sessionRevocationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeService(

            EmployeeRepository employeeRepository,

            BarberShopRepository barberShopRepository,

            UserRepository userRepository,

            AppointmentRepository appointmentRepository,

            EntityManager entityManager,

            EmployeeNotificationService
                employeeNotificationService,

            SessionRevocationService sessionRevocationService) {

        this.employeeRepository = employeeRepository;

        this.barberShopRepository = barberShopRepository;

        this.userRepository = userRepository;

        this.appointmentRepository = appointmentRepository;

        this.entityManager = entityManager;

        this.employeeNotificationService =
            employeeNotificationService;

        this.sessionRevocationService = sessionRevocationService;
    }

    // ==========================================
    // MEVCUT ISLETME SAHIBINI GETIR
    // ==========================================

    private User getCurrentOwnerForMutation(String email) {
        User owner = getCurrentOwner(email);
        return OwnerMutationGuard.lockAndValidate(
                owner, userRepository, entityManager);
    }

    private User getCurrentOwner(String email) {

        User user = userRepository.findByEmail(email)

            .orElseThrow(() ->

                new UnauthorizedException(

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi"));

        if (!user.isActive()) {
            throw new ForbiddenException("ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil.");
        }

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
    // BAGLI CALISAN HESABINI KILITLE
    // ==========================================

    private User lockLinkedEmployeeAccount(

            Employee employee) {

        User account = employee.getUser();

        // Giris hesabi olmayan calisanlar
        // icin null donulur.

        if (account == null) {

            return null;
        }

        // Kilit sirasi: Employee -> User

        User lockedAccount = userRepository

            .findByIdForUpdate(account.getId())

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "EMPLOYEE_ACCOUNT_NOT_FOUND",

                    "Calisan hesabi bulunamadi"));

        // Persistence context icerisindeki
        // eski bilgileri yenile.

        entityManager.refresh(

            lockedAccount,

            LockModeType.PESSIMISTIC_WRITE);

        if (!"EMPLOYEE".equals(lockedAccount.getRole())) {

            throw new ConflictException(

                "INVALID_EMPLOYEE_ACCOUNT_ROLE",

                "Calisan hesabinin rolu gecersiz");
        }

        return lockedAccount;
    }

    // ==========================================
    // CALISANIN TUM OTURUMLARINI IPTAL ET
    // ==========================================

    private void invalidateEmployeeTokens(

            Employee employee) {

        User lockedAccount =

            lockLinkedEmployeeAccount(employee);

        if (lockedAccount == null) {

            return;
        }

        // Bagli hesabin tum eski oturumlarini iptal et.
        sessionRevocationService.revokeAfterAccountDisabled(lockedAccount);

        userRepository.saveAndFlush(lockedAccount);
    }

    // ==========================================
    // CALISAN VE USER BILGILERINI SENKRONIZE ET
    // ==========================================

    private void synchronizeEmployeeAccount(

            Employee employee) {

        User lockedAccount =

            lockLinkedEmployeeAccount(employee);

        // Calisanin giris hesabi yoksa
        // herhangi bir islem yapilmaz.

        if (lockedAccount == null) {

            return;
        }

        // Yalnizca ortak profil alanlari
        // guncellenir.

        lockedAccount.setName(employee.getName());

        lockedAccount.setPhone(employee.getPhone());

        // Sifre, rol, email, aktiflik,
        // passwordChangeRequired ve tokenVersion
        // degerleri degistirilmez.

        User savedAccount =

            userRepository.saveAndFlush(lockedAccount);

        employee.setUser(savedAccount);
    }

    // ==========================================
    // ALAN UZUNLUGUNU KONTROL ET
    // ==========================================

    private void validateLength(

            String value,

            String fieldName,

            int maxLength) {

        if (value != null

                && value.length() > maxLength) {

            throw new BadRequestException(

                "INVALID_FIELD_LENGTH",

                fieldName + " en fazla "

                    + maxLength + " karakter olabilir");
        }
    }

    // ==========================================
    // CALISAN BILGILERINI DOGRULA
    // ==========================================

    private void validateRequest(

            EmployeeRequest request) {

        if (request == null) {

            throw new BadRequestException(

                "INVALID_REQUEST",

                "Calisan bilgileri zorunludur");
        }

        if (request.getName() == null

                || request.getName().isBlank()) {

            throw new BadRequestException(

                "EMPLOYEE_NAME_REQUIRED",

                "Calisan adi zorunludur");
        }

        validateLength(

            request.getName(),

            "Calisan adi",

            255);

        validateLength(

            request.getPhone(),

            "Telefon",

            30);

        validateLength(

            request.getSpecialization(),

            "Uzmanlik",

            255);

        validateLength(

            request.getDescription(),

            "Aciklama",

            1000);
    }

    // ==========================================
    // AKTIF RANDEVULARI KONTROL ET
    // ==========================================

    private void checkActiveAppointments(

            Long employeeId) {

        LocalDateTime now =

            LocalDateTime.now(ZONE_ID);

        List<Appointment> activeAppointments =

            appointmentRepository

                .findActiveFutureAppointments(

                    employeeId,

                    now,

                    BLOCKING_STATUSES,

                    AppointmentStatus.IN_PROGRESS);

        if (!activeAppointments.isEmpty()) {

            throw new ConflictException(

                "ACTIVE_APPOINTMENTS_EXIST",

                "Calisanin "

                    + activeAppointments.size()

                    + " aktif randevusu bulunuyor. "

                    + "Calisan pasif hale getirilemez");
        }
    }

    // ==========================================
    // STRING NORMALIZATION
    // ==========================================

    private String normalizeValue(String value) {

        return value == null

            ? null

            : value.trim();
    }

    // ==========================================
    // PROFIL DEGISIKLIGINI KONTROL ET
    // ==========================================

    private boolean hasProfileChanged(

            Employee employee,

            EmployeeRequest request) {

        return !Objects.equals(

                    employee.getName(),

                    normalizeValue(request.getName()))

            || !Objects.equals(

                    employee.getPhone(),

                    normalizeValue(request.getPhone()))

            || !Objects.equals(

                    employee.getSpecialization(),

                    normalizeValue(
                        request.getSpecialization()))

            || !Objects.equals(

                    employee.getDescription(),

                    normalizeValue(
                        request.getDescription()));
    }

    // ==========================================
    // CALISAN BILGILERINI UYGULA
    // ==========================================

    private void applyRequest(

            Employee employee,

            EmployeeRequest request) {

        employee.setName(

            normalizeValue(request.getName()));

        employee.setPhone(

            normalizeValue(request.getPhone()));

        employee.setSpecialization(

            normalizeValue(
                request.getSpecialization()));

        employee.setDescription(

            normalizeValue(
                request.getDescription()));
    }

    // ==========================================
    // YENI CALISAN OLUSTUR
    // ==========================================

    @Transactional
    public EmployeeResponse createEmployee(

            Long shopId,

            EmployeeRequest request,

            String email) {

        User owner = getCurrentOwnerForMutation(email);

        BarberShop shop = getOwnedShop(

            shopId,

            owner.getId());

        validateRequest(request);

        Employee employee = new Employee();

        employee.setBarberShop(shop);

        employee.setActive(true);

        applyRequest(employee, request);

        Employee savedEmployee =

            employeeRepository.saveAndFlush(employee);

        audit(owner, AuditAction.EMPLOYEE_CREATED, "EMPLOYEE", savedEmployee.getId());
        return new EmployeeResponse(savedEmployee);
    }

    // ==========================================
    // ISLETME CALISANLARINI LISTELE
    // ==========================================

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployees(

            Long shopId,

            String email) {

        User owner = getCurrentOwner(email);

        BarberShop shop = getOwnedShop(

            shopId,

            owner.getId());

        return employeeRepository

            .findByBarberShopId(shop.getId())

            .stream()

            .map(EmployeeResponse::new)

            .toList();
    }

    // ==========================================
    // CALISAN BILGILERINI GUNCELLE
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeResponse updateEmployee(

            Long employeeId,

            EmployeeRequest request,

            String email) {

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        validateRequest(request);

        // Entity degistirilmeden once
        // profil degisikligini kontrol et.

        boolean changed =

            hasProfileChanged(employee, request);

        applyRequest(employee, request);

        // Bagli User hesabinin ad ve telefon
        // bilgilerini de guncelle.

        synchronizeEmployeeAccount(employee);

        Employee updatedEmployee =

            employeeRepository.saveAndFlush(employee);

        // Yalnizca gercek profil degisikligi
        // varsa bildirim olustur.

        if (changed) {
            audit(owner, AuditAction.EMPLOYEE_UPDATED, "EMPLOYEE", updatedEmployee.getId());
        }
        if (changed) {

            employeeNotificationService

                .notifyProfileUpdated(

                    updatedEmployee);
        }

        return new EmployeeResponse(updatedEmployee);
    }

    // ==========================================
    // CALISANI PASIF HALE GETIR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeResponse deactivateEmployee(

            Long employeeId,

            String email) {

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        // Calisan zaten pasifse token surumu
        // tekrar artirilmaz.

        if (!employee.isActive()) {

            return new EmployeeResponse(employee);
        }

        // Aktif randevusu olan calisan
        // pasif hale getirilemez.

        checkActiveAppointments(employeeId);

        // Bagli giris hesabi varsa mevcut
        // oturumlarini gecersiz hale getir.

        invalidateEmployeeTokens(employee);

        employee.setActive(false);

        Employee updatedEmployee =

            employeeRepository.saveAndFlush(employee);

        audit(owner, AuditAction.EMPLOYEE_DEACTIVATED, "EMPLOYEE", updatedEmployee.getId());
        return new EmployeeResponse(updatedEmployee);
    }

    // ==========================================
    // CALISANI AKTIF HALE GETIR
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeResponse activateEmployee(

            Long employeeId,

            String email) {

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        if (employee.isActive()) {

            return new EmployeeResponse(employee);
        }

        User lockedAccount = lockLinkedEmployeeAccount(employee);

        if (lockedAccount != null) {

            sessionRevocationService
                .revokeBeforeAccountActivation(lockedAccount);

            userRepository.saveAndFlush(lockedAccount);
        }

        // User.active degeri degistirilmez.
        employee.setActive(true);

        Employee updatedEmployee =

            employeeRepository.saveAndFlush(employee);

        audit(owner, AuditAction.EMPLOYEE_ACTIVATED, "EMPLOYEE", updatedEmployee.getId());
        return new EmployeeResponse(updatedEmployee);
    }
}