package com.berberapp.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

import com.berberapp.dto.EmployeeProfileResponse;
import com.berberapp.dto.EmployeeProfileUpdateRequest;
import com.berberapp.dto.EmployeeShopResponse;

import com.berberapp.service.EmployeeProfileService;

@RestController
@RequestMapping("/api/employee")
@Tag(
    name = "Employee Profile Management",
    description = """
        Profile management operations
        for authenticated employees.

        Allows employees to retrieve and update
        their own profile information and view
        their associated barber shop information.

        All endpoints require the EMPLOYEE role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeProfileController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeProfileService
        employeeProfileService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeProfileController(
            EmployeeProfileService employeeProfileService) {

        this.employeeProfileService =
            employeeProfileService;
    }

    // ==========================================
    // GET MY PROFILE
    // GET /api/employee/profile
    // ==========================================

    @Operation(
        summary = "Get my employee profile",
        description = """
            Returns profile information belonging
            to the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Profile retrieval and access checks
            are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee profile retrieved successfully"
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
        )
    })
    @GetMapping("/profile")
    public ResponseEntity<EmployeeProfileResponse>
            getMyProfile(

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeProfileResponse response =
            employeeProfileService.getMyProfile(
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // UPDATE MY PROFILE
    // PATCH /api/employee/profile
    // ==========================================

    @Operation(
        summary = "Update my employee profile",
        description = """
            Updates profile information belonging
            to the authenticated employee.

            Updated profile details must be
            provided in the request body.

            Employee identity is obtained from
            the authenticated security context.

            Profile validation and permitted update
            rules are handled by the service layer.

            Returns the updated profile information.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee profile updated successfully"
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
    @PatchMapping("/profile")
    public ResponseEntity<EmployeeProfileResponse>
            updateMyProfile(

                @Valid @RequestBody
                EmployeeProfileUpdateRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeProfileResponse response =
            employeeProfileService.updateMyProfile(
                request,
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET MY SHOP
    // GET /api/employee/shop
    // ==========================================

    @Operation(
        summary = "Get my associated barber shop",
        description = """
            Returns information about the barber shop
            associated with the authenticated employee.

            Employee identity is obtained from
            the authenticated security context.

            Employee and barber shop association
            checks are handled by the service layer.

            No additional request parameters are required.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Associated barber shop retrieved successfully"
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
        )
    })
    @GetMapping("/shop")
    public ResponseEntity<EmployeeShopResponse>
            getMyShop(

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeShopResponse response =
            employeeProfileService.getMyShop(
                authentication.getName());

        return ResponseEntity.ok(response);
    }
}