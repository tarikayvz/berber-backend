
package com.berberapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.RefreshToken;

import com.berberapp.enums.RefreshTokenRevocationReason;

import com.berberapp.repository.RefreshTokenRepository;

@Service
public class SessionRevocationService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final RefreshTokenRepository
            refreshTokenRepository;

    private final Clock clock;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public SessionRevocationService(
            RefreshTokenRepository refreshTokenRepository,
            Clock clock) {

        this.refreshTokenRepository =
                refreshTokenRepository;

        this.clock = clock;
    }

    // ==========================================
    // REVOKE AFTER PASSWORD CHANGE
    // ==========================================

    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void revokeAfterPasswordChange(
            User lockedUser) {

        revokeAllSessions(
                lockedUser,
                RefreshTokenRevocationReason.PASSWORD_CHANGED);
    }

    // ==========================================
    // REVOKE AFTER ACCOUNT DISABLED
    // ==========================================

    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void revokeAfterAccountDisabled(
            User lockedUser) {

        revokeAllSessions(
                lockedUser,
                RefreshTokenRevocationReason.ACCOUNT_DISABLED);
    }

    // ==========================================
    // REVOKE BEFORE ACCOUNT ACTIVATION
    // ==========================================

    /**
     * Pasif hesap veya calisan profili tekrar
     * aktifleştirilmeden once eski oturumlari
     * gecersiz hale getirir.
     *
     * Cagiran servis:
     *
     * 1. Aktif bir transaction icinde olmalidir.
     * 2. User kaydini pessimistic write ile
     *    kilitlemis olmalidir.
     * 3. Gercek bir pasif-aktif gecisi
     *    gerceklestirmelidir.
     *
     * Zaten aktif hesaplar icin cagrilmamalidir.
     */
    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void revokeBeforeAccountActivation(
            User lockedUser) {

        revokeAllSessions(
                lockedUser,
                RefreshTokenRevocationReason.ACCOUNT_DISABLED);
    }

    // ==========================================
    // REVOKE BY ADMIN
    // ==========================================

    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void revokeByAdmin(
            User lockedUser) {

        revokeAllSessions(
                lockedUser,
                RefreshTokenRevocationReason.ADMIN_REVOKED);
    }

    // ==========================================
    // CENTRAL SESSION REVOCATION
    // ==========================================

    private void revokeAllSessions(
            User lockedUser,
            RefreshTokenRevocationReason reason) {

        Objects.requireNonNull(
                lockedUser,
                "Kilitli kullanici zorunludur.");

        Long userId = Objects.requireNonNull(
                lockedUser.getId(),
                "Kullanici ID zorunludur.");

        Objects.requireNonNull(
                reason,
                "Token iptal nedeni zorunludur.");

        Instant now = clock.instant()
                .truncatedTo(ChronoUnit.MICROS);

        // Eski access tokenlari gecersiz hale getir.
        lockedUser.incrementTokenVersion();

        // Iptal edilmemis refresh tokenlari kilitle.
        List<RefreshToken> tokens =
                refreshTokenRepository
                        .findUnrevokedUserTokensForUpdate(
                                userId);

        // Tum eski refresh tokenlari iptal et.
        for (RefreshToken token : tokens) {

            if (!token.isRevoked()) {

                token.revoke(reason, now);
            }
        }

        // Degisiklikleri mevcut transaction
        // icerisinde veritabanina aktar.
        refreshTokenRepository.flush();
    }
}
