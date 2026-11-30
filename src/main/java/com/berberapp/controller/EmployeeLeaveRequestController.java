package com.berberapp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.EmployeeLeaveRequestCreateRequest;
import com.berberapp.dto.EmployeeLeaveRequestUpdateRequest;
import com.berberapp.dto.EmployeeLeaveRequestResponse;

import com.berberapp.enums.LeaveRequestStatus;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.EmployeeLeaveRequestService;

@RestController
@RequestMapping("/api/employee/leave-requests")
@Tag(
    name = "Employee Leave Requests",
    description = """
        Leave request management operations
        for authenticated employees.

        Allows employees to create, list, retrieve,
        update and cancel their own leave requests.

        All endpoints require the EMPLOYEE role.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class EmployeeLeaveRequestController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeLeaveRequestService
        leaveRequestService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveRequestController(
            EmployeeLeaveRequestService leaveRequestService) {

        this.leaveRequestService =
            leaveRequestService;
    }

    // ==========================================
    // GET AUTHENTICATED PRINCIPAL
    // ==========================================

    private AuthenticatedUserPrincipal getPrincipal(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                    instanceof AuthenticatedUserPrincipal principal)) {

            throw new UnauthorizedException(
                "INVALID_AUTHENTICATED_USER",
                "Gecersiz kullanici oturumu");
        }

        return principal;
    }

    // ==========================================
    // CREATE LEAVE REQUEST
    // POST /api/employee/leave-requests
    // ==========================================

    @Operation(
        summary = "Create a leave request",
        description = """
            Creates a new leave request for
            the authenticated employee.

            Leave request details must be
            provided in the request body.

            Employee identity is obtained from
            the authenticated security context.

            Leave request validation and creation
            rules are handled by the service layer.

            Returns the created leave request information.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "201",
            description = "Leave request created successfully"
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
            responseCode = "409",
            ref = OpenApiConfig.CONFLICT_REF
        ),

        @ApiResponse(
            responseCode = "415",
            ref = OpenApiConfig.UNSUPPORTED_MEDIA_TYPE_REF
        )
    })
    @PostMapping
    public ResponseEntity<EmployeeLeaveRequestResponse>
            createLeaveRequest(

                @Valid @RequestBody
                EmployeeLeaveRequestCreateRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.createLeaveRequest(
                request,
                principal);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    // ==========================================
    // GET MY LEAVE REQUESTS
    // GET /api/employee/leave-requests
    // ==========================================

    @Operation(
        summary = "Get my leave requests",
        description = """
            Returns leave requests belonging
            to the authenticated employee.

            Leave request status can optionally
            be provided as a filter.

            Employee identity is obtained from
            the authenticated security context.

            Leave request retrieval and filtering
            are handled by the service layer.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Leave requests retrieved successfully"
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
        )
    })
    @GetMapping
    public ResponseEntity<List<EmployeeLeaveRequestResponse>>
            getMyLeaveRequests(

                @Parameter(
                    description = "Optional leave request status filter",
                    required = false
                )
                @RequestParam(required = false)
                LeaveRequestStatus status,

                @Parameter(hidden = true)
                Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        List<EmployeeLeaveRequestResponse> response =
            leaveRequestService.getMyLeaveRequests(
                status,
                principal);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET MY LEAVE REQUEST BY ID
    // GET /api/employee/leave-requests/{id}
    // ==========================================

    @Operation(
        summary = "Get my leave request by ID",
        description = """
            Returns detailed information about
            the specified leave request.

            Employee identity is obtained from
            the authenticated security context.

            Leave request ownership and access
            checks are handled by the service layer.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Leave request retrieved successfully"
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
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeLeaveRequestResponse>
            getMyLeaveRequestById(

                @Parameter(
                    description = "Unique ID of the leave request",
                    required = true,
                    example = "1"
                )
                @PathVariable("id")
                Long requestId,

                @Parameter(hidden = true)
                Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.getMyLeaveRequestById(
                requestId,
                principal);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // UPDATE LEAVE REQUEST
    // PUT /api/employee/leave-requests/{id}
    // ==========================================

    @Operation(
        summary = "Update my leave request",
        description = """
            Updates the leave request identified
            by the provided request ID.

            Updated leave request details must
            be provided in the request body.

            Employee identity is obtained from
            the authenticated security context.

            Leave request ownership, current status
            and update validation rules are handled
            by the service layer.

            Returns the updated leave request information.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Leave request updated successfully"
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
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeLeaveRequestResponse>
            updateLeaveRequest(

                @Parameter(
                    description = "Unique ID of the leave request",
                    required = true,
                    example = "1"
                )
                @PathVariable("id")
                Long requestId,

                @Valid @RequestBody
                EmployeeLeaveRequestUpdateRequest request,

                @Parameter(hidden = true)
                Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.updateLeaveRequest(
                requestId,
                request,
                principal);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CANCEL LEAVE REQUEST
    // PATCH /api/employee/leave-requests/{id}/cancel
    // ==========================================

    @Operation(
        summary = "Cancel my leave request",
        description = """
            Cancels the leave request identified
            by the provided request ID.

            Employee identity is obtained from
            the authenticated security context.

            Leave request ownership and cancellation
            eligibility are handled by the service layer.

            Returns the updated leave request information.

            Required role: EMPLOYEE.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Leave request cancelled successfully"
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
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<EmployeeLeaveRequestResponse>
            cancelLeaveRequest(

                @Parameter(
                    description = "Unique ID of the leave request",
                    required = true,
                    example = "1"
                )
                @PathVariable("id")
                Long requestId,

                @Parameter(hidden = true)
                Authentication authentication) {

        AuthenticatedUserPrincipal principal =
            getPrincipal(authentication);

        EmployeeLeaveRequestResponse response =
            leaveRequestService.cancelLeaveRequest(
                requestId,
                principal);

        return ResponseEntity.ok(response);
    }
}