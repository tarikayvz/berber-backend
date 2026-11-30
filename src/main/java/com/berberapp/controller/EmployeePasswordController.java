package com.berberapp.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.berberapp.security.AuthenticatedUserPrincipal;
import com.berberapp.exception.UnauthorizedException;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.EmployeeChangePasswordRequest;

import com.berberapp.service.EmployeeAccountService;

@RestController
@RequestMapping("/api/employee")
@Tag(
    name = "Employee Password Management",
    description = """
        Password management operations
        for authenticated employees.

        Allows employees to change the password
        associated with their own user account.

        All endpoints require the EMPLOYEE role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeePasswordController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeAccountService
        employeeAccountService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeePasswordController(
            EmployeeAccountService employeeAccountService) {

        this.employeeAccountService =
            employeeAccountService;
    }

    // ==========================================
    // CHANGE OWN PASSWORD
    // PATCH /api/employee/change-password
    // ==========================================

    @Operation(
        summary = "Change my employee account password",
        description = "Changes the authenticated employee password, clears the password-change requirement and revokes all existing sessions. Existing access tokens are invalidated. Login again after HTTP 204 No Content. Required role: EMPLOYEE."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "204",
            description = "Employee password changed successfully",
            content = @Content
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
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PatchMapping("/change-password")
    public ResponseEntity<Void> changePassword(

            @Valid @RequestBody
            EmployeeChangePasswordRequest request,

            @Parameter(hidden = true)
            @AuthenticationPrincipal AuthenticatedUserPrincipal principal) {

        if (principal == null) {
            throw new UnauthorizedException(
                    "INVALID_ACCESS_TOKEN",
                    "Oturum gecersiz veya suresi dolmus");
        }

        employeeAccountService.changePassword(
            request,
            principal.getUsername(),
            principal.getTokenVersion());

        return ResponseEntity.noContent().build();
    }
}
