package com.berberapp.controller;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.LoginRequest;
import com.berberapp.dto.LoginResponse;
import com.berberapp.dto.RegisterRequest;
import com.berberapp.dto.RefreshTokenRequest;
import com.berberapp.dto.RefreshTokenResponse;

import com.berberapp.dto.ChangePasswordRequest;
import com.berberapp.dto.ChangePasswordResponse;

import com.berberapp.dto.LogoutRequest;
import com.berberapp.dto.LogoutResponse;

import com.berberapp.entity.User;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.AuthService;
import com.berberapp.service.PasswordChangeService;
import com.berberapp.service.RefreshTokenService;

@RestController
@RequestMapping("/api/auth")
@Tag(
    name = "Authentication",
    description = """
        User registration and authentication operations.
        Provides JWT access tokens and refresh tokens
        for secure session management.
        """
)
public class AuthController {
    private com.berberapp.service.SecurityAuditReporter auditReporter;
    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditReporter(com.berberapp.service.SecurityAuditReporter auditReporter) {
        this.auditReporter = auditReporter;
    }


    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AuthService authService;

    private final RefreshTokenService
            refreshTokenService;

    private final PasswordChangeService passwordChangeService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService,
            PasswordChangeService passwordChangeService) {

        this.authService = authService;

        this.refreshTokenService =
                refreshTokenService;

        this.passwordChangeService = passwordChangeService;
    }

    // ==========================================
    // KULLANICI KAYIT
    // ==========================================

    @Operation(
        summary = "Register a new user",
        description = """
            Registers a new user in the BerberApp system.

            Returns the registered user's ID, name,
            email and assigned role.

            Authentication is not required.
            """
    )
    @SecurityRequirements
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "User registered successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody RegisterRequest request) {

        User user = authService.register(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(Map.of(
                "id", user.getId(),
                "name", user.getName(),
                "email", user.getEmail(),
                "role", user.getRole()
            ));
    }

    // ==========================================
    // KULLANICI GIRIS
    // ==========================================

    @Operation(
        summary = "Authenticate user",
        description = """
            Authenticates a user using their login credentials.

            Returns a JWT access token, refresh token,
            expiration durations and user information.

            Each successful login creates a new token family.

            Use the returned token in the Swagger Authorize
            dialog to access protected endpoints.

            The refresh token must be stored securely.

            The expiresIn and refreshExpiresIn fields
            represent expiration durations in seconds.

            The passwordChangeRequired field indicates
            whether the user must change their password.

            Authentication is not required.
            """
    )
    @SecurityRequirements
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Authentication successful"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        LoginResponse response;
        try {
            response = authService.loginWithTokens(request);
        } catch (UnauthorizedException ex) {
            if (auditReporter != null) auditReporter.report(
                com.berberapp.enums.AuditAction.LOGIN_FAILED, "INVALID_CREDENTIALS");
            throw ex;
        }

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(response);
    }

    // ==========================================
    // REFRESH TOKEN ROTATION
    // ==========================================

    @Operation(
        summary = "Refresh authentication tokens",
        description = """
            Exchanges a valid refresh token for a new
            JWT access token and refresh token.

            Each refresh token can only be used once.

            A successful refresh invalidates the previous
            refresh token and creates its replacement.

            The replacement token belongs to the same
            token family and preserves its absolute
            expiration date.

            Reuse of an already consumed refresh token
            may result in revocation of its token family.

            The client must securely replace its previous
            tokens with the newly returned tokens.

            Concurrent refresh requests using the same
            refresh token must be avoided.

            Invalid, expired or revoked refresh tokens return 401.
            Malformed requests return 400.

            A valid JWT access token is not required.
            """
    )
    @SecurityRequirements
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Tokens refreshed successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @PostMapping("/refresh")
    public ResponseEntity<RefreshTokenResponse> refresh(
            @Valid @RequestBody
            RefreshTokenRequest request) {

        RefreshTokenResponse response =
                refreshTokenService.refresh(
                    request.getRefreshToken()
                );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(response);
    }

    // ==========================================
    // LOGOUT - SINGLE SESSION
    // ==========================================

    @Operation(summary = "Logout from current session",
        description = """
            Revokes the supplied refresh token family. A JWT is not required.
            A well-formed unknown or already revoked refresh token also returns 200.
            Existing access tokens remain valid until expiration unless separately invalidated.
            Delete local credentials after logout.
            """)
    @SecurityRequirements
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Logout successful"),
        @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST_REF),
        @ApiResponse(responseCode = "415", ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF),
        @ApiResponse(responseCode = "500", ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF)
    })
    @PostMapping("/logout")
    public ResponseEntity<LogoutResponse> logout(
            @Valid @RequestBody LogoutRequest request) {

        LogoutResponse response = refreshTokenService.logout(
                request.getRefreshToken());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(response);
    }

    // ==========================================
    // LOGOUT ALL - ALL USER SESSIONS
    // ==========================================

    @Operation(summary = "Logout from all sessions",
        description = """
            Requires a valid Bearer access token. Revokes all refresh token families
            and invalidates previous access tokens for the authenticated user.
            Employees with a required password change may also use this endpoint.
            Login again to obtain new credentials.
            """)
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "All sessions revoked"),
        @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED_REF),
        @ApiResponse(responseCode = "500", ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF)
    })
    @PostMapping("/logout-all")
    public ResponseEntity<LogoutResponse> logoutAll(
            @AuthenticationPrincipal AuthenticatedUserPrincipal principal) {

        if (principal == null) {
            throw new UnauthorizedException(
                "INVALID_ACCESS_TOKEN",
                "Oturum gecersiz veya suresi dolmus");
        }

        LogoutResponse response = refreshTokenService.logoutAll(
                principal.getUserId(), principal.getTokenVersion());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(response);
    }
    // ==========================================
    // CHANGE PASSWORD
    // ==========================================

    @Operation(
        summary = "Change current user's password",
        description = "Changes the password and revokes all existing sessions. Employees must use their dedicated password change endpoint. Login again after success."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Password changed successfully"),
        @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST_REF),
        @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED_REF),
        @ApiResponse(responseCode = "403", ref = OpenApiConfig.FORBIDDEN_REF),
        @ApiResponse(responseCode = "415", ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF),
        @ApiResponse(responseCode = "500", ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF)
    })
    @PatchMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse> changePassword(
            @AuthenticationPrincipal AuthenticatedUserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {

        if (principal == null) {
            throw new UnauthorizedException(
                "INVALID_ACCESS_TOKEN",
                "Oturum gecersiz veya suresi dolmus");
        }

        ChangePasswordResponse response = passwordChangeService.changePassword(
                principal.getUserId(), principal.getTokenVersion(), request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(response);
    }
}
