
package com.berberapp.service;

import java.nio.charset.StandardCharsets;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.ChangePasswordRequest;
import com.berberapp.dto.ChangePasswordResponse;

import com.berberapp.entity.User;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.UserRepository;

@Service
public class PasswordChangeService {

    private AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int MIN_PASSWORD_LENGTH = 8;

    private static final int MAX_PASSWORD_BYTES = 72;

    private static final String EMPLOYEE_ROLE =
            "EMPLOYEE";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final SessionRevocationService
            sessionRevocationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public PasswordChangeService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            SessionRevocationService sessionRevocationService) {

        this.userRepository = userRepository;

        this.passwordEncoder = passwordEncoder;

        this.sessionRevocationService =
                sessionRevocationService;
    }

    // ==========================================
    // CHANGE PASSWORD
    // ==========================================

    @Transactional
    public ChangePasswordResponse changePassword(
            Long userId,
            long authenticatedTokenVersion,
            ChangePasswordRequest request) {

        // 1. Validate authenticated user.

        if (userId == null) {
            throw invalidSession();
        }

        // 2. Validate request.

        validateRequest(request);

        // 3. Lock user before modifying account.

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(this::invalidSession);

        // 4. Validate account status.

        if (!user.isActive()) {
            throw invalidSession();
        }

        // 5. Revalidate token version after locking.

        if (user.getTokenVersion()
                != authenticatedTokenVersion) {

            throw invalidSession();
        }

        // 6. Employees must use their own
        //    password change mechanism.

        if (EMPLOYEE_ROLE.equals(user.getRole())) {

            throw new BadRequestException(
                "EMPLOYEE_PASSWORD_CHANGE_REQUIRED",
                "Calisanlar kendi sifre degistirme "
                    + "ekranini kullanmalidir"
            );
        }

        // 7. Validate current password.

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                "INVALID_CURRENT_PASSWORD",
                "Mevcut sifre hatali"
            );
        }

        // 8. Prevent password reuse.

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                "SAME_PASSWORD",
                "Yeni sifre mevcut sifre ile ayni olamaz"
            );
        }

        // 9. Encode and update password.

        String encodedPassword =
                passwordEncoder.encode(
                    request.getNewPassword()
                );

        user.setPassword(encodedPassword);

        // 10. Revoke all existing sessions.

        sessionRevocationService
                .revokeAfterPasswordChange(user);

        // 11. Return response.
        //     Changes are committed by transaction.

        if (auditLogService != null) {
            auditLogService.recordSuccess(user.getId(), user.getRole(),
                com.berberapp.enums.AuditAction.PASSWORD_CHANGED, "USER", user.getId(), "PASSWORD_CHANGED");
        }
        return new ChangePasswordResponse(
            "Sifre basariyla degistirildi"
        );
    }

    // ==========================================
    // REQUEST VALIDATION
    // ==========================================

    private void validateRequest(
            ChangePasswordRequest request) {

        if (request == null) {

            throw new BadRequestException(
                "INVALID_REQUEST",
                "Sifre degistirme istegi gecersiz"
            );
        }

        String currentPassword =
                request.getCurrentPassword();

        String newPassword =
                request.getNewPassword();

        if (currentPassword == null
                || currentPassword.isBlank()) {

            throw new BadRequestException(
                "CURRENT_PASSWORD_REQUIRED",
                "Mevcut sifre bos olamaz"
            );
        }

        if (newPassword == null
                || newPassword.isBlank()) {

            throw new BadRequestException(
                "NEW_PASSWORD_REQUIRED",
                "Yeni sifre bos olamaz"
            );
        }

        if (currentPassword.getBytes(
                StandardCharsets.UTF_8).length
                    > MAX_PASSWORD_BYTES) {

            throw new BadRequestException(
                "PASSWORD_TOO_LONG",
                "Mevcut sifre 72 byte degerini asamaz"
            );
        }

        if (newPassword.length()
                < MIN_PASSWORD_LENGTH) {

            throw new BadRequestException(
                "PASSWORD_TOO_SHORT",
                "Yeni sifre en az 8 karakter olmalidir"
            );
        }

        if (newPassword.getBytes(
                StandardCharsets.UTF_8).length
                    > MAX_PASSWORD_BYTES) {

            throw new BadRequestException(
                "PASSWORD_TOO_LONG",
                "Yeni sifre 72 byte degerini asamaz"
            );
        }
    }

    // ==========================================
    // EXCEPTION HELPERS
    // ==========================================

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(
            "INVALID_ACCESS_TOKEN",
            "Oturum gecersiz veya suresi dolmus"
        );
    }
}
