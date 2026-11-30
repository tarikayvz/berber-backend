package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

import com.berberapp.dto.EmployeeRequest;
import com.berberapp.dto.EmployeeResponse;

import com.berberapp.service.EmployeeService;

@RestController
@RequestMapping("/api/owner")
@Tag(
    name = "Owner Employee Management",
    description = """
        Employee management operations for barber owners.

        Allows authenticated business owners to create,
        list, update, activate and deactivate employees
        associated with their barber shops.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeService
        employeeService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeController(
            EmployeeService employeeService) {

        this.employeeService = employeeService;
    }

    // ==========================================
    // YENI CALISAN OLUSTUR
    // ==========================================

    @Operation(
        summary = "Create a new employee",
        description = """
            Creates a new employee record
            for the specified barber shop.

            Employee details must be provided
            in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Business ownership and employee validation
            are handled by the service layer.

            Returns the created employee information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Employee created successfully"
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
    @PostMapping("/shops/{shopId}/employees")
    public ResponseEntity<EmployeeResponse>
            createEmployee(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long shopId,

                @Valid @RequestBody
                EmployeeRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeResponse response =
            employeeService.createEmployee(
                shopId,
                request,
                authentication.getName());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // CALISANLARI LISTELE
    // ==========================================

    @Operation(
        summary = "Get barber shop employees",
        description = """
            Returns the employees associated
            with the specified barber shop.

            Owner identity is obtained from
            the authenticated security context.

            Business ownership and employee access
            checks are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employees retrieved successfully"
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
    @GetMapping("/shops/{shopId}/employees")
    public ResponseEntity<List<EmployeeResponse>>
            getEmployees(

                @Parameter(
                    description = "Unique ID of the barber shop",
                    required = true,
                    example = "1"
                )
                @PathVariable Long shopId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            employeeService.getEmployees(
                shopId,
                authentication.getName()));
    }

    // ==========================================
    // CALISANI GUNCELLE
    // ==========================================

    @Operation(
        summary = "Update an employee",
        description = """
            Updates the employee identified
            by the provided employee ID.

            Updated employee information must
            be provided in the request body.

            Employee ownership and validation checks
            are handled by the service layer.

            Returns the updated employee information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee updated successfully"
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
    @PutMapping("/employees/{employeeId}")
    public ResponseEntity<EmployeeResponse>
            updateEmployee(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Valid @RequestBody
                EmployeeRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            employeeService.updateEmployee(
                employeeId,
                request,
                authentication.getName()));
    }

    // ==========================================
    // CALISANI PASIF HALE GETIR
    // ==========================================

    @Operation(
        summary = "Deactivate an employee",
        description = "Deactivates the employee profile without changing the linked account active flag. On an actual transition, all linked sessions are revoked and existing access tokens invalidated. Blocking appointments may prevent deactivation. Repeated requests are no-ops. Required role: BARBER_OWNER."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee deactivated successfully"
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
    @PatchMapping("/employees/{employeeId}/deactivate")
    public ResponseEntity<EmployeeResponse>
            deactivateEmployee(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            employeeService.deactivateEmployee(
                employeeId,
                authentication.getName()));
    }

    // ==========================================
    // CALISANI AKTIF HALE GETIR
    // ==========================================

    @Operation(
        summary = "Activate an employee",
        description = "Activates the employee profile without changing the linked account active flag. On an actual transition, old linked sessions are revoked before activation. A profile without an account can be activated. Repeated requests are no-ops. Login requires both profile and account to be active. Required role: BARBER_OWNER."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee activated successfully"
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
    @PatchMapping("/employees/{employeeId}/activate")
    public ResponseEntity<EmployeeResponse>
            activateEmployee(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            employeeService.activateEmployee(
                employeeId,
                authentication.getName()));
    }
}