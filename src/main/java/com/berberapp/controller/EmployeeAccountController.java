package com.berberapp.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.EmployeeAccountCreateRequest;
import com.berberapp.dto.EmployeeAccountResetPasswordRequest;
import com.berberapp.dto.EmployeeAccountResponse;

import com.berberapp.service.EmployeeAccountService;

@RestController
@RequestMapping("/api/owner/employees")
@Tag(
    name = "Owner Employee Account Management",
    description = """
        Employee account management operations
        for barber business owners.

        Allows authenticated owners to create,
        view, activate and deactivate employee
        accounts and reset employee passwords.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeAccountController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeAccountService
        employeeAccountService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeAccountController(
            EmployeeAccountService employeeAccountService) {

        this.employeeAccountService =
            employeeAccountService;
    }

    // ==========================================
    // CREATE EMPLOYEE ACCOUNT
    // ==========================================

    @Operation(
        summary = "Create an employee account",
        description = """
            Creates a user account for the employee
            identified by the provided employee ID.

            Account creation details must be
            provided in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and account creation
            rules are handled by the service layer.

            Returns the created account information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Employee account created successfully"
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
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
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
    @PostMapping("/{employeeId}/account")
    public ResponseEntity<EmployeeAccountResponse>
            createAccount(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable("employeeId")
                Long employeeId,

                @Valid @RequestBody
                EmployeeAccountCreateRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeAccountResponse response =
            employeeAccountService.createAccount(
                employeeId,
                request,
                authentication.getName());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // GET EMPLOYEE ACCOUNT
    // ==========================================

    @Operation(
        summary = "Get an employee account",
        description = """
            Returns account information for
            the specified employee.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and account access
            checks are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee account retrieved successfully"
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
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        )
    })
    @GetMapping("/{employeeId}/account")
    public ResponseEntity<EmployeeAccountResponse>
            getAccount(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable("employeeId")
                Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeAccountResponse response =
            employeeAccountService.getAccount(
                employeeId,
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // RESET EMPLOYEE PASSWORD
    // ==========================================

    @Operation(
        summary = "Reset an employee account password",
        description = "Resets the password to the supplied temporary password, requires a password change at next login and revokes all existing sessions. Existing access tokens are invalidated. Required role: BARBER_OWNER."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee password reset successfully"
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
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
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
    @PatchMapping("/{employeeId}/account/reset-password")
    public ResponseEntity<EmployeeAccountResponse>
            resetPassword(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable("employeeId")
                Long employeeId,

                @Valid @RequestBody
                EmployeeAccountResetPasswordRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeAccountResponse response =
            employeeAccountService.resetPassword(
                employeeId,
                request,
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // ACTIVATE EMPLOYEE ACCOUNT
    // ==========================================

    @Operation(
        summary = "Activate an employee account",
        description = "Activates the linked account only when the employee profile is active. Old sessions are revoked before an actual activation. Repeated requests for an active account are no-ops. Password and password-change requirement are preserved. Required role: BARBER_OWNER."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee account activated successfully"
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
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        ),

        @ApiResponse(
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        )
    })
    @PatchMapping("/{employeeId}/account/activate")
    public ResponseEntity<EmployeeAccountResponse>
            activateAccount(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable("employeeId")
                Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeAccountResponse response =
            employeeAccountService.activateAccount(
                employeeId,
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // DEACTIVATE EMPLOYEE ACCOUNT
    // ==========================================

    @Operation(
        summary = "Deactivate an employee account",
        description = "Deactivates the linked login account without changing the employee profile. All existing sessions are revoked on an actual transition. Repeated requests are no-ops. Required role: BARBER_OWNER."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee account deactivated successfully"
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
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        ),

        @ApiResponse(
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        )
    })
    @PatchMapping("/{employeeId}/account/deactivate")
    public ResponseEntity<EmployeeAccountResponse>
            deactivateAccount(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable("employeeId")
                Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeAccountResponse response =
            employeeAccountService.deactivateAccount(
                employeeId,
                authentication.getName());

        return ResponseEntity.ok(response);
    }
}