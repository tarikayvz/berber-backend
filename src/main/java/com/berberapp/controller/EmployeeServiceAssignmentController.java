package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

import com.berberapp.dto.EmployeeServiceAssignmentRequest;
import com.berberapp.dto.EmployeeServiceAssignmentResponse;

import com.berberapp.service.EmployeeServiceAssignmentService;

@RestController
@RequestMapping("/api/owner")
@Tag(
    name = "Owner Employee Service Assignments",
    description = """
        Employee service assignment operations
        for authenticated barber business owners.

        Allows owners to assign services to employees,
        retrieve employee-service associations
        and remove existing service assignments.

        All endpoints require the BARBER_OWNER role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeServiceAssignmentController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeServiceAssignmentService
        assignmentService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeServiceAssignmentController(
            EmployeeServiceAssignmentService assignmentService) {

        this.assignmentService = assignmentService;
    }

    // ==========================================
    // CALISANA HIZMET ATA
    // POST /api/owner/employees/{employeeId}/services
    // ==========================================

    @Operation(
        summary = "Assign a service to an employee",
        description = """
            Assigns the specified service
            to the selected employee.

            Employee ID must be provided
            as a path parameter.

            Service ID must be provided
            in the request body.

            Owner identity is obtained from
            the authenticated security context.

            Ownership, service compatibility and
            assignment validation rules are handled
            by the service layer.

            Returns the created service assignment.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Service assigned to employee successfully"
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
    @PostMapping("/employees/{employeeId}/services")
    public ResponseEntity<EmployeeServiceAssignmentResponse>
            assignService(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Valid @RequestBody
                EmployeeServiceAssignmentRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        EmployeeServiceAssignmentResponse response =
            assignmentService.assignService(
                employeeId,
                request.getServiceId(),
                authentication.getName());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // CALISANIN HIZMETLERINI LISTELE
    // GET /api/owner/employees/{employeeId}/services
    // ==========================================

    @Operation(
        summary = "Get services assigned to an employee",
        description = """
            Returns service assignments associated
            with the specified employee.

            Employee ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Employee ownership and service assignment
            retrieval are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employee service assignments retrieved successfully"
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
    @GetMapping("/employees/{employeeId}/services")
    public ResponseEntity<List<EmployeeServiceAssignmentResponse>>
            getEmployeeServices(

                @Parameter(
                    description = "Unique ID of the employee",
                    required = true,
                    example = "1"
                )
                @PathVariable Long employeeId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            assignmentService.getEmployeeServices(
                employeeId,
                authentication.getName()));
    }

    // ==========================================
    // HIZMETI VEREN CALISANLARI LISTELE
    // GET /api/owner/services/{serviceId}/employees
    // ==========================================

    @Operation(
        summary = "Get employees assigned to a service",
        description = """
            Returns employee-service assignments
            associated with the specified service.

            Service ID must be provided
            as a path parameter.

            Owner identity is obtained from
            the authenticated security context.

            Service ownership and employee assignment
            retrieval are handled by the service layer.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Employees assigned to the service retrieved successfully"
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
    @GetMapping("/services/{serviceId}/employees")
    public ResponseEntity<List<EmployeeServiceAssignmentResponse>>
            getServiceEmployees(

                @Parameter(
                    description = "Unique ID of the barber service",
                    required = true,
                    example = "2"
                )
                @PathVariable Long serviceId,

                @Parameter(hidden = true)
                Authentication authentication) {

        return ResponseEntity.ok(
            assignmentService.getServiceEmployees(
                serviceId,
                authentication.getName()));
    }

    // ==========================================
    // HIZMET ESLESTIRMESINI KALDIR
    // DELETE /api/owner/employees/{employeeId}/services/{serviceId}
    // ==========================================

    @Operation(
        summary = "Remove a service assignment from an employee",
        description = """
            Removes the service assignment identified
            by the provided employee and service IDs.

            Both employee ID and service ID must
            be provided as path parameters.

            Owner identity is obtained from
            the authenticated security context.

            Ownership, assignment existence and
            removal rules are handled by the service layer.

            Returns HTTP 204 No Content
            after successful removal.

            Required role: BARBER_OWNER.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "204",
            description = "Employee service assignment removed successfully",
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
        "/employees/{employeeId}/services/{serviceId}")
    public ResponseEntity<Void> removeService(

            @Parameter(
                description = "Unique ID of the employee",
                required = true,
                example = "1"
            )
            @PathVariable Long employeeId,

            @Parameter(
                description = "Unique ID of the barber service",
                required = true,
                example = "2"
            )
            @PathVariable Long serviceId,

            @Parameter(hidden = true)
            Authentication authentication) {

        assignmentService.removeService(
            employeeId,
            serviceId,
            authentication.getName());

        return ResponseEntity.noContent().build();
    }
}