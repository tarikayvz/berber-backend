package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

import com.berberapp.dto.EmployeeLeaveRequest;
import com.berberapp.dto.EmployeeLeaveResponse;

import com.berberapp.service.EmployeeLeaveService;

@RestController
@RequestMapping("/api/owner")
@Tag(
    name = "Owner Employee Leave Management",
    description = """
        Employee leave management operations
        for barber business owners.

        Allows authenticated owners to create,
        list, retrieve, update and delete employee
        leave records.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeLeaveController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeLeaveService
        leaveService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveController(
            EmployeeLeaveService leaveService) {

        this.leaveService = leaveService;
    }

    // ==========================================
    // IZIN OLUSTUR
    // ==========================================

    @Operation(
        summary = "Create an employee leave",
        description = """
            Creates a new leave record for
            the specified employee.

            Leave details must be provided
            in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and leave creation
            rules are handled by the service layer.

            Returns the created leave information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Employee leave created successfully"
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
    @PostMapping("/employees/{employeeId}/leaves")
    public ResponseEntity<EmployeeLeaveResponse>
            createLeave(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Valid @RequestBody
                EmployeeLeaveRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeLeaveResponse response =
            leaveService.createLeave(
                employeeId,
                request,
                authentication.getName());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // CALISANIN IZINLERINI LISTELE
    // ==========================================

    @Operation(
        summary = "Get employee leaves",
        description = """
            Returns the leave records associated
            with the specified employee.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and leave access
            checks are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leaves retrieved successfully"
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
    @GetMapping("/employees/{employeeId}/leaves")
    public ResponseEntity<List<EmployeeLeaveResponse>>
            getEmployeeLeaves(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            leaveService.getEmployeeLeaves(
                employeeId,
                authentication.getName()));
    }

    // ==========================================
    // IZIN DETAYINI GETIR
    // ==========================================

    @Operation(
        summary = "Get employee leave by ID",
        description = """
            Returns detailed information about
            the specified employee leave record.

            Owner identity is obtained from
            the authenticated security context.

            Leave ownership and access checks
            are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave retrieved successfully"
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
    @GetMapping("/leaves/{leaveId}")
    public ResponseEntity<EmployeeLeaveResponse>
            getLeaveById(

                @Parameter(
                    description = "Unique ID of the employee leave record",
                    required = true,
                    example = "1"
                )
                @PathVariable Long leaveId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            leaveService.getLeaveById(
                leaveId,
                authentication.getName()));
    }

    // ==========================================
    // IZIN GUNCELLE
    // ==========================================

    @Operation(
        summary = "Update an employee leave",
        description = """
            Updates the leave record identified
            by the provided employee and leave IDs.

            Updated leave details must be
            provided in the request body.

            Employee ownership, leave association
            and validation rules are handled
            by the service layer.

            Returns the updated leave information.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee leave updated successfully"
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
    @PutMapping(
        "/employees/{employeeId}/leaves/{leaveId}")
    public ResponseEntity<EmployeeLeaveResponse>
            updateLeave(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(
                    description = "Unique ID of the employee leave record",
                    required = true,
                    example = "5"
                )
                @PathVariable Long leaveId,

                @Valid @RequestBody
                EmployeeLeaveRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            leaveService.updateLeave(
                employeeId,
                leaveId,
                request,
                authentication.getName()));
    }

    // ==========================================
    // IZIN SIL
    // ==========================================

    @Operation(
        summary = "Delete an employee leave",
        description = """
            Deletes the leave record identified
            by the provided employee and leave IDs.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership, leave association
            and deletion rules are handled
            by the service layer.

            Returns HTTP 204 No Content
            after successful deletion.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "204",
            description = "Employee leave deleted successfully",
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
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        ),

        @ApiResponse(
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        )
    })
    @DeleteMapping(
        "/employees/{employeeId}/leaves/{leaveId}")
    public ResponseEntity<Void> deleteLeave(

            @Parameter(
                description = "Unique ID of the employee",
                required = true,
                example = "1"
            )
            @PathVariable Long employeeId,

            @Parameter(
                description = "Unique ID of the employee leave record",
                required = true,
                example = "5"
            )
            @PathVariable Long leaveId,

            @Parameter(hidden = true)
            Authentication authentication) {

        leaveService.deleteLeave(
            employeeId,
            leaveId,
            authentication.getName());

        return ResponseEntity.noContent().build();
    }
}