
package com.berberapp.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.IssuedRefreshToken;
import com.berberapp.dto.RefreshTokenResponse;
import com.berberapp.dto.RefreshTokenRotationResult;
import com.berberapp.dto.LogoutResponse;

import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.BadRequestException;

import com.berberapp.security.RefreshTokenGenerator;

@Service
public class RefreshTokenService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final RefreshTokenTransactionService
            transactionService;

    private final RefreshTokenGenerator
            tokenGenerator;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public RefreshTokenService(
            RefreshTokenTransactionService transactionService,
            RefreshTokenGenerator tokenGenerator) {

        this.transactionService = transactionService;
        this.tokenGenerator = tokenGenerator;
    }

    // ==========================================
    // ISSUE INITIAL REFRESH TOKEN
    // ==========================================

    @Transactional(
        propagation = Propagation.MANDATORY
    )
    public IssuedRefreshToken issueInitialToken(
            Long userId,
            long authenticatedTokenVersion) {

        return transactionService.issueInitialToken(
            userId,
            authenticatedTokenVersion
        );
    }

    // ==========================================
    // REFRESH TOKEN ROTATION
    // ==========================================

    @Transactional(
        propagation = Propagation.NEVER
    )
    public RefreshTokenResponse refresh(
            String rawToken) {

        if (!tokenGenerator.isValidTokenFormat(
                rawToken)) {

            throw invalidToken();
        }

        String tokenHash =
                tokenGenerator.hashToken(rawToken);

        RefreshTokenRotationResult result =
                transactionService.rotateToken(
                    tokenHash
                );

        if (!result.isSuccess()) {

            throw invalidToken();
        }

        return result.getResponse();
    }

    // ==========================================
    // LOGOUT - SINGLE SESSION
    // ==========================================

    @Transactional(
        propagation = Propagation.NEVER
    )
    public LogoutResponse logout(String rawToken) {

        if (!tokenGenerator.isValidTokenFormat(
                rawToken)) {

            throw new BadRequestException(
                "INVALID_REFRESH_TOKEN_FORMAT",
                "Refresh token formati gecersiz"
            );
        }

        String tokenHash =
                tokenGenerator.hashToken(rawToken);

        transactionService.logout(tokenHash);

        return new LogoutResponse(
            "Cikis basarili"
        );
    }

    // ==========================================
    // LOGOUT ALL - ALL USER SESSIONS
    // ==========================================

    @Transactional(
        propagation = Propagation.NEVER
    )
    public LogoutResponse logoutAll(
            Long userId,
            long authenticatedTokenVersion) {

        transactionService.logoutAll(
            userId,
            authenticatedTokenVersion
        );

        return new LogoutResponse(
            "Tum oturumlardan cikis yapildi"
        );
    }

    // ==========================================
    // EXCEPTION HELPERS
    // ==========================================

    private UnauthorizedException invalidToken() {

        return new UnauthorizedException(
            "INVALID_REFRESH_TOKEN",
            "Refresh token gecersiz veya suresi dolmus"
        );
    }
}
