package com.berberapp.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.berberapp.enums.AuditAction;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeAccountCreateRequest;
import com.berberapp.dto.EmployeeAccountResetPasswordRequest;
import com.berberapp.dto.EmployeeAccountResponse;
import com.berberapp.dto.EmployeeChangePasswordRequest;

import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@Service
public class EmployeeAccountService {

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


    private static final String OWNER_ROLE = "BARBER_OWNER";
    private static final String EMPLOYEE_ROLE = "EMPLOYEE";

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final int MAX_EMAIL_LENGTH = 255;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;
    private final SessionRevocationService sessionRevocationService;

    public EmployeeAccountService(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EntityManager entityManager,
            SessionRevocationService sessionRevocationService) {

        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
        this.sessionRevocationService = sessionRevocationService;
    }

    // ==========================================
    // CURRENT USER
    // ==========================================

    private User getCurrentUser(String email) {

        if (email == null || email.isBlank()) {
            throw new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "USER_NOT_FOUND",
                                "Kullanici bulunamadi."));

        if (!user.isActive()) {
            throw new ForbiddenException(
                    "ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil.");
        }

        return user;
    }

    private User getCurrentOwnerForMutation(String email) {
        User owner = getCurrentOwner(email);
        return OwnerMutationGuard.lockAndValidate(
                owner, userRepository, entityManager);
    }

    private User getCurrentOwner(String email) {

        User user = getCurrentUser(email);

        if (!OWNER_ROLE.equals(user.getRole())) {
            throw new ForbiddenException(
                    "OWNER_ROLE_REQUIRED",
                    "Bu islem icin isletme sahibi olmalisiniz.");
        }

        return user;
    }

    // ==========================================
    // EMPLOYEE OWNERSHIP
    // ==========================================

    private void validateEmployeeId(Long employeeId) {

        if (employeeId == null || employeeId <= 0) {
            throw new BadRequestException(
                    "INVALID_EMPLOYEE_ID",
                    "Gecersiz calisan ID.");
        }
    }

    private Employee getOwnedEmployee(
            Long employeeId,
            Long ownerId) {

        validateEmployeeId(employeeId);

        return employeeRepository
                .findByIdAndBarberShopOwnerId(
                        employeeId,
                        ownerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "EMPLOYEE_NOT_FOUND",
                                "Calisan bulunamadi."));
    }

    private Employee lockOwnedEmployee(
            Long employeeId,
            Long ownerId) {

        validateEmployeeId(employeeId);

        return employeeRepository
                .findOwnedEmployeeForUpdate(
                        employeeId,
                        ownerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "EMPLOYEE_NOT_FOUND",
                                "Calisan bulunamadi."));
    }

    // ==========================================
    // ACCOUNT VALIDATION
    // ==========================================

    private void validateEmployeeActive(Employee employee) {

        if (!employee.isActive()) {
            throw new ConflictException(
                    "EMPLOYEE_INACTIVE",
                    "Calisan aktif durumda degil.");
        }
    }

    private User getEmployeeAccount(Employee employee) {

        User user = employee.getUser();

        if (user == null) {
            throw new ResourceNotFoundException(
                    "EMPLOYEE_ACCOUNT_NOT_FOUND",
                    "Calisana ait giris hesabi bulunamadi.");
        }

        if (!EMPLOYEE_ROLE.equals(user.getRole())) {
            throw new ConflictException(
                    "INVALID_EMPLOYEE_ACCOUNT_ROLE",
                    "Calisan hesabinin rolu gecersiz.");
        }

        return user;
    }

    private User lockEmployeeAccount(Employee employee) {

        User account = getEmployeeAccount(employee);

        User lockedAccount = userRepository
                .findByIdForUpdate(account.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "EMPLOYEE_ACCOUNT_NOT_FOUND",
                                "Calisan hesabi bulunamadi."));

        entityManager.refresh(
                lockedAccount,
                LockModeType.PESSIMISTIC_WRITE);

        if (!EMPLOYEE_ROLE.equals(lockedAccount.getRole())) {
            throw new ConflictException(
                    "INVALID_EMPLOYEE_ACCOUNT_ROLE",
                    "Calisan hesabinin rolu gecersiz.");
        }

        return lockedAccount;
    }

    // ==========================================
    // EMAIL VALIDATION
    // ==========================================

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new BadRequestException(
                    "EMAIL_REQUIRED",
                    "E-posta adresi zorunludur.");
        }

        String normalizedEmail = email
                .trim()
                .toLowerCase(Locale.ROOT);

        if (normalizedEmail.length() > MAX_EMAIL_LENGTH
                || !EMAIL_PATTERN
                        .matcher(normalizedEmail)
                        .matches()) {

            throw new BadRequestException(
                    "INVALID_EMAIL",
                    "Gecersiz e-posta adresi.");
        }

        return normalizedEmail;
    }

    // ==========================================
    // PASSWORD VALIDATION
    // ==========================================

    private void validatePassword(String password) {

        if (password == null || password.isBlank()) {
            throw new BadRequestException(
                    "PASSWORD_REQUIRED",
                    "Sifre zorunludur.");
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException(
                    "PASSWORD_TOO_SHORT",
                    "Sifre en az 8 karakter olmalidir.");
        }

        if (password.getBytes(StandardCharsets.UTF_8)
                .length > MAX_PASSWORD_BYTES) {

            throw new BadRequestException(
                    "PASSWORD_TOO_LONG",
                    "Sifre en fazla 72 UTF-8 byte olabilir.");
        }
    }

    private void validateCurrentPassword(String password) {

        if (password == null || password.isBlank()) {
            throw new BadRequestException(
                    "CURRENT_PASSWORD_REQUIRED",
                    "Mevcut sifre zorunludur.");
        }

        if (password.getBytes(StandardCharsets.UTF_8)
                .length > MAX_PASSWORD_BYTES) {

            throw new BadRequestException(
                    "INVALID_CURRENT_PASSWORD",
                    "Mevcut sifre gecersiz.");
        }
    }

    // ==========================================
    // CREATE EMPLOYEE ACCOUNT
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeAccountResponse createAccount(
            Long employeeId,
            EmployeeAccountCreateRequest request,
            String email) {

        if (request == null) {
            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Hesap olusturma bilgileri zorunludur.");
        }

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(
                employeeId,
                owner.getId());

        validateEmployeeActive(employee);

        if (employee.getUser() != null) {
            throw new ConflictException(
                    "EMPLOYEE_ACCOUNT_ALREADY_EXISTS",
                    "Calisanin zaten bir giris hesabi var.");
        }

        String normalizedEmail =
                normalizeEmail(request.getEmail());

        validatePassword(request.getTemporaryPassword());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException(
                    "EMAIL_ALREADY_EXISTS",
                    "Bu e-posta adresi zaten kullaniliyor.");
        }

        User user = new User();

        user.setName(employee.getName());
        user.setEmail(normalizedEmail);
        user.setPhone(employee.getPhone());

        user.setPassword(
                passwordEncoder.encode(
                        request.getTemporaryPassword()));

        user.setRole(EMPLOYEE_ROLE);
        user.setActive(true);
        user.setPasswordChangeRequired(true);

        // Yeni kullanicinin tokenVersion degeri 0.

        User savedUser;

        try {

            savedUser = userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {

            throw new ConflictException(
                    "ACCOUNT_CREATION_CONFLICT",
                    "Hesap olusturulamadi. "
                    + "Hesap bilgileri baska bir kayitla cakisti.");
        }

        employee.setUser(savedUser);

        Employee savedEmployee =
                employeeRepository.saveAndFlush(employee);

        audit(owner, AuditAction.EMPLOYEE_ACCOUNT_CREATED, "USER", savedUser.getId());
        return new EmployeeAccountResponse(savedEmployee);
    }

    // ==========================================
    // GET EMPLOYEE ACCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public EmployeeAccountResponse getAccount(
            Long employeeId,
            String email) {

        User owner = getCurrentOwner(email);

        Employee employee = getOwnedEmployee(
                employeeId,
                owner.getId());

        return new EmployeeAccountResponse(employee);
    }

    // ==========================================
    // RESET EMPLOYEE PASSWORD
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeAccountResponse resetPassword(
            Long employeeId,
            EmployeeAccountResetPasswordRequest request,
            String email) {

        if (request == null) {
            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Sifre sifirlama bilgileri zorunludur.");
        }

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(
                employeeId,
                owner.getId());

        User account = lockEmployeeAccount(employee);

        String temporaryPassword =
                request.getTemporaryPassword();

        validatePassword(temporaryPassword);

        if (passwordEncoder.matches(
                temporaryPassword,
                account.getPassword())) {

            throw new BadRequestException(
                    "PASSWORD_UNCHANGED",
                    "Yeni gecici sifre mevcut sifreden "
                    + "farkli olmalidir.");
        }

        account.setPassword(
                passwordEncoder.encode(temporaryPassword));

        account.setPasswordChangeRequired(true);

        // Sifre sifirlama sonrasi tum eski oturumlari iptal et.
        sessionRevocationService.revokeAfterPasswordChange(account);

        User savedAccount =
                userRepository.saveAndFlush(account);

        employee.setUser(savedAccount);

        audit(owner, AuditAction.PASSWORD_RESET, "USER", savedAccount.getId());
        return new EmployeeAccountResponse(employee);
    }

    // ==========================================
    // ACTIVATE EMPLOYEE ACCOUNT
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeAccountResponse activateAccount(
            Long employeeId,
            String email) {

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(
                employeeId,
                owner.getId());

        validateEmployeeActive(employee);

        User account = lockEmployeeAccount(employee);

        if (!account.isActive()) {

            // Pasiflik doneminden kalan eski oturumlari iptal et.
            sessionRevocationService.revokeBeforeAccountActivation(account);

            account.setActive(true);

            userRepository.saveAndFlush(account);
            audit(owner, AuditAction.ACCOUNT_ACTIVATED, "USER", account.getId());
        }

        return new EmployeeAccountResponse(employee);
    }

    // ==========================================
    // DEACTIVATE EMPLOYEE ACCOUNT
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeAccountResponse deactivateAccount(
            Long employeeId,
            String email) {

        User owner = getCurrentOwnerForMutation(email);

        Employee employee = lockOwnedEmployee(
                employeeId,
                owner.getId());

        User account = lockEmployeeAccount(employee);

        if (account.isActive()) {

            account.setActive(false);

            // Hesap kapatildiginda tum eski oturumlari iptal et.
            sessionRevocationService
                    .revokeAfterAccountDisabled(account);

            userRepository.saveAndFlush(account);
            audit(owner, AuditAction.ACCOUNT_DISABLED, "USER", account.getId());
        }

        return new EmployeeAccountResponse(employee);
    }

    // ==========================================
    // EMPLOYEE CHANGE OWN PASSWORD
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void changePassword(
            EmployeeChangePasswordRequest request,
            String email,
            long authenticatedTokenVersion) {

        if (request == null) {
            throw new BadRequestException(
                    "INVALID_REQUEST",
                    "Sifre degistirme bilgileri zorunludur.");
        }

        User currentUser = getCurrentUser(email);

        if (!EMPLOYEE_ROLE.equals(currentUser.getRole())) {
            throw new ForbiddenException(
                    "EMPLOYEE_ROLE_REQUIRED",
                    "Bu islem sadece calisanlar icindir.");
        }

        Employee employee = employeeRepository
                .findByUserIdForUpdate(currentUser.getId())
                .orElseThrow(() ->
                        new ForbiddenException(
                                "EMPLOYEE_ACCOUNT_NOT_LINKED",
                                "Kullanici bir calisana bagli degil."));

        validateEmployeeActive(employee);

        User account = lockEmployeeAccount(employee);

        if (!Objects.equals(
                account.getId(),
                currentUser.getId())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ACCOUNT_MISMATCH",
                    "Calisan hesabi eslesmiyor.");
        }

        // Kilit beklenirken hesap durumu degismis olabilir.
        // lockEmployeeAccount metodu kaydi yeniler.

        if (!account.isActive()) {
            throw new ForbiddenException(
                    "ACCOUNT_INACTIVE",
                    "Calisan hesabi aktif degil.");
        }

        if (account.getTokenVersion() != authenticatedTokenVersion) {
            throw new UnauthorizedException(
                    "INVALID_ACCESS_TOKEN",
                    "Oturum gecersiz veya suresi dolmus");
        }

        validateCurrentPassword(
                request.getCurrentPassword());

        validatePassword(request.getNewPassword());

        if (!Objects.equals(
                request.getNewPassword(),
                request.getConfirmPassword())) {

            throw new BadRequestException(
                    "PASSWORDS_DO_NOT_MATCH",
                    "Yeni sifreler eslesmiyor.");
        }

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                account.getPassword())) {

            throw new BadRequestException(
                    "INVALID_CURRENT_PASSWORD",
                    "Mevcut sifre yanlis.");
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                account.getPassword())) {

            throw new BadRequestException(
                    "PASSWORD_UNCHANGED",
                    "Yeni sifre mevcut sifreden farkli olmalidir.");
        }

        account.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()));

        account.setPasswordChangeRequired(false);

        // Access ve refresh tokenlari ayni transaction icinde iptal et.
        sessionRevocationService.revokeAfterPasswordChange(account);

        userRepository.saveAndFlush(account);
        audit(account, AuditAction.PASSWORD_CHANGED, "USER", account.getId());
    }
}
