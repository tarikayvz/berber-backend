package com.berberapp.service;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.config.RefreshTokenProperties;
import com.berberapp.dto.IssuedRefreshToken;
import com.berberapp.dto.RefreshTokenResponse;
import com.berberapp.dto.RefreshTokenRotationResult;
import com.berberapp.dto.RefreshTokenRotationResult.Status;
import com.berberapp.entity.RefreshToken;
import com.berberapp.entity.User;
import com.berberapp.enums.RefreshTokenRevocationReason;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.repository.UserRepository;
import com.berberapp.security.CustomUserDetailsService;
import com.berberapp.security.JwtService;
import com.berberapp.security.RefreshTokenGenerator;
@Service
public class RefreshTokenTransactionService {

    private AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }
    // ==========================================
    // DEPENDENCIES
    // ==========================================
    private final RefreshTokenRepository
            refreshTokenRepository;
    private final UserRepository userRepository;
    private final RefreshTokenGenerator tokenGenerator;
    private final RefreshTokenProperties properties;
    private final CustomUserDetailsService
            customUserDetailsService;
    private final JwtService jwtService;
    private final Clock clock;
    private final long accessTokenExpiration;
    // ==========================================
    // CONSTRUCTOR
    // ==========================================
    public RefreshTokenTransactionService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            RefreshTokenGenerator tokenGenerator,
            RefreshTokenProperties properties,
            CustomUserDetailsService customUserDetailsService,
            JwtService jwtService,
            Clock clock,
            @Value("${jwt.expiration}")
            long accessTokenExpiration) {
        this.refreshTokenRepository =
                refreshTokenRepository;
        this.userRepository = userRepository;
        this.tokenGenerator = tokenGenerator;
        this.properties = properties;
        this.customUserDetailsService =
                customUserDetailsService;
        this.jwtService = jwtService;
        this.clock = clock;
        this.accessTokenExpiration =
                accessTokenExpiration;
    }
    // ==========================================
    // CREATE INITIAL REFRESH TOKEN
    // ==========================================
    @Transactional(propagation = Propagation.MANDATORY)
    public IssuedRefreshToken issueInitialToken(
            Long userId,
            long authenticatedTokenVersion) {
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(this::invalidToken);
        if (!isAccountAvailable(user)) {
            throw invalidToken();
        }
        if (user.getTokenVersion()
                != authenticatedTokenVersion) {
            throw invalidToken();
        }
        Instant now = currentTime();
        Instant expiresAt = now
                .plus(properties.getExpiration())
                .truncatedTo(ChronoUnit.MICROS);
        String rawToken =
                tokenGenerator.generateToken();
        String tokenHash =
                tokenGenerator.hashToken(rawToken);
        RefreshToken refreshToken =
                new RefreshToken(
                    user,
                    tokenHash,
                    UUID.randomUUID(),
                    user.getTokenVersion(),
                    now,
                    expiresAt
                );
        refreshTokenRepository
                .saveAndFlush(refreshToken);
        return new IssuedRefreshToken(
                rawToken,
                expiresAt
        );
    }
    // ==========================================
    // REFRESH TOKEN ROTATION
    // ==========================================
    @Transactional(
    	    propagation = Propagation.REQUIRES_NEW
    	)
    	public RefreshTokenRotationResult rotateToken(
    	        String tokenHash) {
    	    // 0. Kullanici ID'sini ayni transaction
    	    // icerisinde bul.
    	    Long userId = refreshTokenRepository
    	            .findUserIdByTokenHash(tokenHash)
    	            .orElse(null);
    	    if (userId == null) {
    	        return failure(Status.INVALID_TOKEN);
    	    }
    	    // 1. Kullanici kaydini kilitle.

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElse(null);

        if (user == null) {
            return failure(Status.INVALID_TOKEN);
        }
        // 2. Refresh token kaydini kilitle.
        RefreshToken currentToken =
                refreshTokenRepository
                    .findByTokenHashForUpdate(tokenHash)
                    .orElse(null);
        if (currentToken == null) {
            return failure(Status.INVALID_TOKEN);
        }
        if (!user.getId().equals(
                currentToken.getUser().getId())) {
            return failure(Status.INVALID_TOKEN);
        }
        Instant now = currentTime();
        // 3. Hesap aktiflik kontrolu.
        if (!isAccountAvailable(user)) {
            revokeUserTokens(
                user.getId(),
                RefreshTokenRevocationReason
                    .ACCOUNT_DISABLED,
                now
            );
            return failure(Status.ACCOUNT_DISABLED);
        }
        // 4. Token version kontrolu.
        if (!currentToken.matchesTokenVersion(
                user.getTokenVersion())) {
            revokeFamily(
                currentToken.getFamilyId(),
                RefreshTokenRevocationReason
                    .TOKEN_VERSION_CHANGED,
                now
            );
            return failure(
                Status.TOKEN_VERSION_CHANGED
            );
        }
        // 5. Expiration kontrolu.
        if (currentToken.isExpired(now)) {
            return failure(Status.EXPIRED_TOKEN);
        }
        // 6. Reuse detection.
        if (currentToken.isUsed()) {
            boolean firstDetection = !currentToken.isRevoked();
            revokeFamily(
                currentToken.getFamilyId(),
                RefreshTokenRevocationReason
                    .TOKEN_REUSE,
                now
            );
            if (firstDetection && auditLogService != null) {
                auditLogService.recordCommittedFailure(user.getId(), user.getRole(),
                    com.berberapp.enums.AuditAction.TOKEN_REUSE_DETECTED,
                    "USER", user.getId(), "TOKEN_REUSE");
            }
            return failure(Status.TOKEN_REUSE);
        }
        // 7. Revocation kontrolu.
        if (currentToken.isRevoked()) {
            return failure(Status.REVOKED_TOKEN);
        }
        // 8. Genel aktiflik kontrolu.
        if (!currentToken.isActive(now)) {
            return failure(Status.INVALID_TOKEN);
        }
        // 9. Eski tokeni kullanilmis olarak isaretle.
        //
        // Yeni token eklenmeden once flush yapilir.
        // Partial unique index ihlali engellenir.
        currentToken.markAsUsed(now);
        refreshTokenRepository.flush();
        // 10. Yeni refresh token olustur.
        String newRawToken =
                tokenGenerator.generateToken();
        String newTokenHash =
                tokenGenerator.hashToken(newRawToken);
        RefreshToken replacement =
                new RefreshToken(
                    user,
                    newTokenHash,
                    currentToken.getFamilyId(),
                    user.getTokenVersion(),
                    now,
                    currentToken.getExpiresAt()
                );
        replacement = refreshTokenRepository
                .saveAndFlush(replacement);
        // 11. Eski token ile yeni tokeni bagla.
        currentToken.assignReplacement(
                replacement
        );
        refreshTokenRepository.flush();
        // 12. Yeni access token olustur.
        String accessToken =
                jwtService.generateToken(user);
        long refreshExpiresIn = Math.max(
            0L,
            Duration.between(
                currentTime(),
                replacement.getExpiresAt()
            ).getSeconds()
        );
        // 13. Basarili rotation sonucu.
        RefreshTokenResponse response =
                new RefreshTokenResponse(
                    accessToken,
                    newRawToken,
                    accessTokenExpiration / 1000L,
                    refreshExpiresIn,
                    user.isPasswordChangeRequired()
                );
        if (auditLogService != null) {
            auditLogService.recordSuccess(user.getId(), user.getRole(),
                com.berberapp.enums.AuditAction.REFRESH_SUCCESS,
                "USER", user.getId(), "TOKEN_ROTATED");
        }
        return RefreshTokenRotationResult
                .success(response);
    }
    // ==========================================
    // LOGOUT - SINGLE TOKEN FAMILY
    // ==========================================
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logout(String tokenHash) {
        Long userId = refreshTokenRepository
                .findUserIdByTokenHash(tokenHash)
                .orElse(null);
        if (userId == null) {
            return;
        }

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElse(null);
        if (user == null) {
            return;
        }

        RefreshToken token = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElse(null);
        if (token == null || !user.getId().equals(
                token.getUser().getId())) {
            return;
        }
        if (token.isRevoked()) {
            return;
        }

        revokeFamily(
            token.getFamilyId(),
            RefreshTokenRevocationReason.LOGOUT,
            currentTime()
        );
        if (auditLogService != null) {
            auditLogService.recordSuccess(user.getId(), user.getRole(),
                com.berberapp.enums.AuditAction.LOGOUT, "USER", user.getId(), "SESSION_REVOKED");
        }

    }

    // ==========================================
    // LOGOUT ALL - ALL USER SESSIONS
    // ==========================================
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logoutAll(
            Long userId,
            long authenticatedTokenVersion) {
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(this::invalidSession);

        if (!isAccountAvailable(user)
                || user.getTokenVersion() != authenticatedTokenVersion) {
            throw invalidSession();
        }

        Instant now = currentTime();
        user.incrementTokenVersion();
        revokeUserTokens(
            user.getId(),
            RefreshTokenRevocationReason.LOGOUT_ALL,
            now
        );
        if (auditLogService != null) {
            auditLogService.recordSuccess(user.getId(), user.getRole(),
                com.berberapp.enums.AuditAction.LOGOUT_ALL, "USER", user.getId(), "SESSIONS_REVOKED");
        }

    }

    private UnauthorizedException invalidSession() {
        return new UnauthorizedException(
            "INVALID_ACCESS_TOKEN",
            "Oturum gecersiz veya suresi dolmus"
        );
    }

    // ==========================================
    // REVOKE TOKEN FAMILY
    // ==========================================
    private void revokeFamily(
            UUID familyId,
            RefreshTokenRevocationReason reason,
            Instant now) {
        List<RefreshToken> tokens =
                refreshTokenRepository
                    .findFamilyForUpdate(familyId);
        for (RefreshToken token : tokens) {
            if (!token.isRevoked()) {
                token.revoke(reason, now);
            }
        }
        refreshTokenRepository.flush();
    }
    // ==========================================
    // REVOKE ALL USER TOKENS
    // ==========================================
    private void revokeUserTokens(
            Long userId,
            RefreshTokenRevocationReason reason,
            Instant now) {
        List<RefreshToken> tokens =
                refreshTokenRepository
                    .findUnrevokedUserTokensForUpdate(
                        userId
                    );
        for (RefreshToken token : tokens) {
            token.revoke(reason, now);
        }
        refreshTokenRepository.flush();
    }
    // ==========================================
    // ACCOUNT VALIDATION
    // ==========================================
    private boolean isAccountAvailable(User user) {
        if (!user.isActive()) {
            return false;
        }
        try {
            User activeUser =
                    customUserDetailsService
                        .loadActiveUser(
                            user.getEmail()
                        );
            return user.getId().equals(
                activeUser.getId()
            );
        } catch (UsernameNotFoundException exception) {
            return false;
        }
    }
    // ==========================================
    // TIME MANAGEMENT
    // ==========================================
    private Instant currentTime() {
        return clock.instant()
                .truncatedTo(ChronoUnit.MICROS);
    }
    // ==========================================
    // FAILURE RESULT
    // ==========================================
    private RefreshTokenRotationResult failure(
            Status status) {
        return RefreshTokenRotationResult
                .failure(status);
    }
    // ==========================================
    // EXCEPTION MANAGEMENT
    // ==========================================
    private UnauthorizedException invalidToken() {
        return new UnauthorizedException(
            "INVALID_REFRESH_TOKEN",
            "Refresh token gecersiz veya suresi dolmus"
        );
    }
}
